using System.Security.Claims;
using System.Text.Json;
using Dapper;
using MySqlConnector;

// Author: Chen Qijiang
static class Insights
{
    private const string ActionSelect = """
        SELECT id,'CREATE_REMINDER' AS actionType,CONCAT(title,' daily at ',remindTime) AS description,status
        FROM reminders WHERE userId=@uid
        """;

    public static void Map(RouteGroupBuilder api)
    {
        api.MapGet("/chat/history", async (MySqlConnection db, ClaimsPrincipal user) =>
            (await db.QueryAsync("""
                SELECT id,role,content,createdAt FROM messages WHERE userId=@uid ORDER BY id
                """, new { uid = user.Id() })).Select(m =>
                    new { m.id, m.role, m.content, m.createdAt, sources = Array.Empty<string>() }));
        api.MapPost("/chat", Chat).AddEndpointFilter(HandleAiErrors);
        api.MapPost("/agent/analyse", Analyse).AddEndpointFilter(HandleAiErrors);
        api.MapGet("/pending-actions", (MySqlConnection db, ClaimsPrincipal user) =>
            db.QueryAsync(ActionSelect + " AND status='PENDING' ORDER BY id", new { uid = user.Id() }));
        api.MapPost("/pending-actions/{id:long}/approve", (MySqlConnection db, ClaimsPrincipal user, long id) =>
            Decide(db, user.Id(), id, true));
        api.MapPost("/pending-actions/{id:long}/reject", (MySqlConnection db, ClaimsPrincipal user, long id) =>
            Decide(db, user.Id(), id, false));
        api.MapGet("/reminders", async (MySqlConnection db, ClaimsPrincipal user) =>
        {
            var reminders = await db.QueryAsync("""
                SELECT id,title,remindTime FROM reminders WHERE userId=@uid AND status='APPROVED' ORDER BY remindTime
                """, new { uid = user.Id() });
            return reminders.Select(r => new { r.id, r.title, r.remindTime, repeatDaily = true, source = "AI" });
        });
        api.MapDelete("/reminders/{id:long}", async (MySqlConnection db, ClaimsPrincipal user, long id) =>
            await db.ExecuteAsync("DELETE FROM reminders WHERE id=@id AND userId=@uid AND status='APPROVED'",
                new { id, uid = user.Id() }) == 1 ? Results.NoContent() : Results.NotFound());
    }

    private static async ValueTask<object?> HandleAiErrors(EndpointFilterInvocationContext context, EndpointFilterDelegate next)
    {
        try { return await next(context); }
        catch (Exception e) when (e is HttpRequestException or JsonException or TaskCanceledException)
        {
            return Results.Problem(statusCode: 503, title: "AI unavailable. Check Ollama and the configured model.");
        }
    }

    private static async Task<IResult> Chat(ChatRequest input, MySqlConnection db, ClaimsPrincipal user,
        Coach coach, CancellationToken cancellation)
    {
        if (string.IsNullOrWhiteSpace(input.Message) || input.Message.Length > 2000)
            return Results.Problem(statusCode: 400, title: "Enter a question up to 2000 characters.");
        var uid = user.Id();
        var reply = await coach.Chat(db, uid, input.Message.Trim(), cancellation);
        var createdAt = DateTime.UtcNow;
        var first = await db.ExecuteScalarAsync<long>("""
            INSERT INTO messages(userId,role,content,createdAt)
            VALUES(@uid,'USER',@Message,@createdAt),(@uid,'ASSISTANT',@reply,@createdAt);
            SELECT LAST_INSERT_ID()
            """, new { uid, input.Message, reply, createdAt });
        return Results.Ok(new { id = first + 1, reply, createdAt, sources = Array.Empty<string>() });
    }

    private static async Task<IResult> Decide(MySqlConnection db, long uid, long id, bool approve)
    {
        await db.OpenAsync();
        await using var tx = await db.BeginTransactionAsync();
        var action = await db.QuerySingleOrDefaultAsync(ActionSelect + " AND id=@id AND status='PENDING' FOR UPDATE",
            new { uid, id }, tx);
        if (action == null) return Results.NotFound();
        var status = approve ? "APPROVED" : "REJECTED";
        await db.ExecuteAsync(approve ? "UPDATE reminders SET status='APPROVED' WHERE id=@id AND userId=@uid"
            : "DELETE FROM reminders WHERE id=@id AND userId=@uid", new { id, uid }, tx);
        await tx.CommitAsync();
        return Results.Ok(new { id, action.actionType, action.description, status });
    }

    private static async Task<IResult> Analyse(MySqlConnection db, ClaimsPrincipal user, Coach coach,
        CancellationToken cancellation)
    {
        var uid = user.Id();
        var tools = new List<string> { "getWeek" };
        var week = await Records.Summary(db, uid);
        var avg = week.Averages;
        List<long> created = [], pending = [];
        ReminderPlan? plan = null;
        var summary = "Log a few days of sleep, exercise, water or mood to start your review.";
        if (week.Days.Any(d => d.SleepHours + d.NapHours + d.ExerciseMinutes + d.WaterMl > 0 || d.Mood != null))
        {
            tools.Add("getGoals");
            var goals = (await Profile.Goals(db, uid)).Where(g => g.Active).ToArray();
            var choices = new List<string>();
            foreach (var goal in goals)
            {
                var below = goal.GoalType switch
                {
                    "SLEEP" => avg.SleepDays >= 3 && avg.SleepHours < goal.TargetValue,
                    "WATER" => avg.WaterDays >= 3 && avg.WaterMl < goal.TargetValue,
                    "EXERCISE" => avg.ExerciseMinutesPerWeek > 0 && avg.ExerciseMinutesPerWeek < goal.TargetValue,
                    _ => false
                };
                if (below) choices.Add(goal.GoalType);
            }
            if (choices.Count > 0)
            {
                tools.Add("selectHabit");
                plan = await coach.Analyse(week, goals, choices, cancellation);
            }
            var stats = new List<string>();
            if (avg.SleepDays > 0) stats.Add($"Sleep: {avg.SleepHours} h/night ({avg.SleepDays} of 7 nights).");
            if (avg.WaterDays > 0) stats.Add($"Water: {avg.WaterMl} ml/day ({avg.WaterDays} of 7 days).");
            if (avg.ExerciseMinutesPerWeek > 0) stats.Add($"Exercise: {avg.ExerciseMinutesPerWeek} min this week.");
            var moods = week.Days.Where(d => d.Mood != null).ToArray();
            if (moods.Length > 0) stats.Add($"Mood: {moods.Average(d => d.Mood):0.#}/5.");
            var naps = week.Days.Sum(d => d.NapHours);
            if (naps > 0) stats.Add($"Naps: {naps:0.#} h.");
            stats.Add(plan?.Habit ?? "Keep logging your habits. No new reminder is needed today.");
            summary = string.Join(" ", stats);
        }

        await db.OpenAsync();
        await using var tx = await db.BeginTransactionAsync();
        if (plan != null)
        {
            tools.Add("getPreferences");
            var p = await Profile.Settings(db, uid, tx);
            var automatic = p.AllowAutoReminders && string.CompareOrdinal(plan.Time, p.ReminderWindowStart) >= 0
                && string.CompareOrdinal(plan.Time, p.ReminderWindowEnd) <= 0;
            var exists = await db.ExecuteScalarAsync<bool>(
                "SELECT EXISTS(SELECT 1 FROM reminders WHERE userId=@uid AND goalType=@GoalType)",
                new { uid, plan.GoalType }, tx);
            if (!exists)
            {
                tools.Add(automatic ? "createReminder" : "requestApproval");
                var id = await db.ExecuteScalarAsync<long>("""
                    INSERT INTO reminders(userId,goalType,title,remindTime,status) VALUES(@uid,@GoalType,@Title,@Time,@status);
                    SELECT LAST_INSERT_ID()
                    """, new { uid, plan.GoalType, plan.Title, plan.Time, status = automatic ? "APPROVED" : "PENDING" }, tx);
                (automatic ? created : pending).Add(id);
                summary += automatic ? " A daily reminder was added." : " A reminder is waiting for your approval.";
            }
        }
        var runId = await db.ExecuteScalarAsync<long>("""
            INSERT INTO analyses(userId,summary,tools) VALUES(@uid,@summary,@trace);
            SELECT LAST_INSERT_ID()
            """, new { uid, summary, trace = string.Join(", ", tools) }, tx);
        await tx.CommitAsync();
        return Results.Ok(new { runId, status = "COMPLETED", summary, createdReminderIds = created, pendingActionIds = pending, tools });
    }
}
