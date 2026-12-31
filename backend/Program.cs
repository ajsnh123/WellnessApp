// Author: Chen Qijiang
using System.Security.Cryptography;
using Dapper;
using Microsoft.AspNetCore.Authentication.JwtBearer;
using Microsoft.IdentityModel.Tokens;
using MySqlConnector;

var builder = WebApplication.CreateBuilder(args);
var connection = builder.Configuration.GetConnectionString("Wellness")
    ?? throw new InvalidOperationException("Set ConnectionStrings__Wellness before starting.");
builder.Services.AddScoped(_ => new MySqlConnection(connection));
builder.Services.AddHttpClient<Coach>(client =>
{
    client.BaseAddress = new Uri(builder.Configuration["Ollama:Url"] ?? "http://localhost:11434/");
    client.Timeout = TimeSpan.FromSeconds(50);
});

// A restart invalidates previous access tokens.
var key = new SymmetricSecurityKey(RandomNumberGenerator.GetBytes(32));
builder.Services.AddSingleton(key);
builder.Services.AddAuthentication(JwtBearerDefaults.AuthenticationScheme).AddJwtBearer(options =>
{
    options.MapInboundClaims = false;
    options.TokenValidationParameters = new()
    {
        ValidIssuer = "WellnessApi",
        ValidAudience = "WellnessApp",
        IssuerSigningKey = key,
        ValidateIssuerSigningKey = true,
        ClockSkew = TimeSpan.Zero
    };
    options.Events = new JwtBearerEvents
    {
        OnTokenValidated = async context =>
        {
            var db = context.HttpContext.RequestServices.GetRequiredService<MySqlConnection>();
            var user = context.Principal!;
            if (!await db.ExecuteScalarAsync<bool>(
                "SELECT EXISTS(SELECT 1 FROM sessions WHERE userId=@uid AND tokenId=@token AND expiresAt>UTC_TIMESTAMP())",
                new { uid = user.Id(), token = user.Token() }))
                context.Fail("Session expired");
        }
    };
});
builder.Services.AddAuthorization();
var app = builder.Build();
await using (var db = new MySqlConnection(connection))
{
    await db.ExecuteAsync(await File.ReadAllTextAsync(Path.Combine(AppContext.BaseDirectory, "schema.sql")));
}
app.UseAuthentication();
app.UseAuthorization();
var api = app.MapGroup("/api").RequireAuthorization();
Accounts.Map(api);
Records.Map(api);
Profile.Map(api);
Insights.Map(api);
app.Run();
