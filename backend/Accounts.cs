using System.Security.Claims;
using System.IdentityModel.Tokens.Jwt;
using System.Text.RegularExpressions;
using Dapper;
using Microsoft.AspNetCore.Identity;
using Microsoft.IdentityModel.Tokens;
using MySqlConnector;

// Author: Chen Qijiang
record Credentials(string Username, string Password, string? DisplayName);
// Author: Chen Qijiang
record Account(long Id, string Username, string PasswordHash, string? DisplayName);

// Author: Chen Qijiang
static class Accounts
{
    private static readonly PasswordHasher<string> Hasher = new();

    public static long Id(this ClaimsPrincipal user) => long.Parse(user.FindFirstValue("sub")!);
    public static string Token(this ClaimsPrincipal user) => user.FindFirstValue("jti")!;

    public static void Map(RouteGroupBuilder api)
    {
        api.MapPost("/auth/register", Register).AllowAnonymous();
        api.MapPost("/auth/login", Login).AllowAnonymous();
        api.MapPost("/auth/logout", async (ClaimsPrincipal user, MySqlConnection db) =>
        {
            await db.ExecuteAsync("DELETE FROM sessions WHERE tokenId=@token", new { token = user.Token() });
            return Results.NoContent();
        });
    }

    private static async Task<IResult> Register(Credentials input, MySqlConnection db)
    {
        var errors = new Dictionary<string, string[]>();
        if (!Regex.IsMatch(input.Username ?? "", @"\A[A-Za-z0-9_]{3,30}\z"))
            errors["username"] = ["Use 3-30 letters, digits or underscores"];
        if (string.IsNullOrWhiteSpace(input.Password) || input.Password.Length is < 8 or > 256)
            errors["password"] = ["Use 8-256 characters"];
        if (input.DisplayName?.Length > 80) errors["displayName"] = ["Use up to 80 characters"];
        if (errors.Count > 0) return Results.ValidationProblem(errors);

        await db.OpenAsync();
        await using var tx = await db.BeginTransactionAsync();
        try
        {
            var id = await db.ExecuteScalarAsync<long>("""
                INSERT INTO users(username,passwordHash,displayName) VALUES(@Username,@hash,@DisplayName);
                SELECT LAST_INSERT_ID();
                """, new { input.Username, hash = Hasher.HashPassword(input.Username!, input.Password), input.DisplayName }, tx);
            await db.ExecuteAsync("""
                INSERT INTO goals(userId,goalType,targetValue,unit)
                VALUES(@id,'SLEEP',8,'h'),(@id,'EXERCISE',150,'min'),(@id,'WATER',2000,'ml')
                """, new { id }, tx);
            await tx.CommitAsync();
            return Results.Ok(new { id, input.Username, input.DisplayName });
        }
        catch (MySqlException ex) when (ex.Number == 1062)
        {
            return Results.Problem(statusCode: 409, title: "Username already taken");
        }
    }

    private static async Task<IResult> Login(Credentials input, MySqlConnection db, SymmetricSecurityKey key)
    {
        var user = await db.QuerySingleOrDefaultAsync<Account>(
            "SELECT id,username,passwordHash,displayName FROM users WHERE username=@Username", new { input.Username });
        if (user == null || string.IsNullOrEmpty(input.Password) || input.Password.Length > 256 ||
            Hasher.VerifyHashedPassword(user.Username, user.PasswordHash, input.Password) == PasswordVerificationResult.Failed)
            return Results.Unauthorized();

        var tokenId = Guid.NewGuid().ToString("N");
        var expiresAt = DateTime.UtcNow.AddHours(12);
        var jwt = new JwtSecurityToken("WellnessApi", "WellnessApp",
            [new Claim("sub", user.Id.ToString()), new Claim("jti", tokenId)],
            expires: expiresAt, signingCredentials: new SigningCredentials(key, SecurityAlgorithms.HmacSha256));
        await db.ExecuteAsync("""
            DELETE FROM sessions WHERE userId=@Id AND expiresAt<=UTC_TIMESTAMP();
            INSERT INTO sessions(tokenId,userId,expiresAt) VALUES(@tokenId,@Id,@expiresAt)
            """, new { tokenId, user.Id, expiresAt });
        return Results.Ok(new
        {
            token = new JwtSecurityTokenHandler().WriteToken(jwt), expiresAt,
            user = new { user.Id, user.Username, user.DisplayName }
        });
    }
}
