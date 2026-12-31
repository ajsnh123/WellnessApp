using System.Security.Claims;
using Dapper;
using MySqlConnector;

// Author: Chen Qijiang
record Goal(string GoalType, double TargetValue, bool Active, string? Unit = null);
// Author: Chen Qijiang
record Preferences(bool AllowAutoReminders, bool AllowNotifications, string ReminderWindowStart, string ReminderWindowEnd);

// Author: Chen Qijiang
static class Profile
{
    public static void Map(RouteGroupBuilder api)
    {
        api.MapGet("/goals", (ClaimsPrincipal user, MySqlConnection db) => Goals(db, user.Id()));
        api.MapPut("/goals", SaveGoals);
        api.MapGet("/preferences", (ClaimsPrincipal user, MySqlConnection db) => Settings(db, user.Id()));
        api.MapPut("/preferences", SaveSettings);
    }

    public static Task<IEnumerable<Goal>> Goals(MySqlConnection db, long uid) =>
        db.QueryAsync<Goal>("SELECT goalType,targetValue,active,unit FROM goals WHERE userId=@uid", new { uid });

    public static Task<Preferences> Settings(MySqlConnection db, long uid, MySqlTransaction? tx = null) =>
        db.QuerySingleAsync<Preferences>("""
            SELECT allowAutoReminders,allowNotifications,reminderWindowStart,reminderWindowEnd
            FROM users WHERE id=@uid
            """ + (tx == null ? "" : " FOR UPDATE"), new { uid }, tx);

    private static async Task<IResult> SaveGoals(Goal[] goals, ClaimsPrincipal user, MySqlConnection db)
    {
        if (goals.Length == 0 || goals.Select(g => g.GoalType).Distinct().Count() != goals.Length ||
            goals.Any(g => g.GoalType switch
            {
                "SLEEP" => g.TargetValue is < 4 or > 12,
                "EXERCISE" => g.TargetValue is < 30 or > 1500,
                "WATER" => g.TargetValue is < 500 or > 5000,
                _ => true
            })) return Results.BadRequest();

        var uid = user.Id();
        await db.OpenAsync();
        await using var tx = await db.BeginTransactionAsync();
        await db.ExecuteAsync("""
            UPDATE goals SET targetValue=@TargetValue,active=@Active WHERE userId=@uid AND goalType=@GoalType
            """, goals.Select(g => new { uid, g.TargetValue, g.Active, g.GoalType }), tx);
        await tx.CommitAsync();
        return Results.Ok(await Goals(db, uid));
    }

    private static async Task<IResult> SaveSettings(Preferences p, ClaimsPrincipal user, MySqlConnection db)
    {
        if (!TimeOnly.TryParseExact(p.ReminderWindowStart, "HH:mm", out var start) ||
            !TimeOnly.TryParseExact(p.ReminderWindowEnd, "HH:mm", out var end) || start >= end)
            return Results.BadRequest();
        await db.ExecuteAsync("""
            UPDATE users SET allowAutoReminders=@AllowAutoReminders,allowNotifications=@AllowNotifications,
                reminderWindowStart=@ReminderWindowStart,reminderWindowEnd=@ReminderWindowEnd WHERE id=@uid
            """, new { uid = user.Id(), p.AllowAutoReminders, p.AllowNotifications, p.ReminderWindowStart, p.ReminderWindowEnd });
        return Results.Ok(p);
    }
}
