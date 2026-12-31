using System.Globalization;
using System.Security.Claims;
using Dapper;
using MySqlConnector;

// Author: Chen Qijiang
record RecordRequest(string RecordType, string RecordDate, double Value, string? SleepKind,
    string? ExerciseType, string? Note);
// Author: Chen Qijiang
record Day(string Date, double SleepHours, double NapHours, double ExerciseMinutes, double WaterMl, double? Mood);
// Author: Chen Qijiang
record Averages(double? SleepHours, int SleepDays, double ExerciseMinutesPerWeek, double? WaterMl, int WaterDays);
// Author: Chen Qijiang
record Week(string From, string To, Day[] Days, Averages Averages);

// Author: Chen Qijiang
static class Records
{
    private const string Select = """
        SELECT id,recordType,DATE_FORMAT(recordDate,'%Y-%m-%d') AS recordDate,value,unit,
               sleepKind,exerciseType,note,createdAt,updatedAt FROM records WHERE userId=@uid
        """;

    public static void Map(RouteGroupBuilder api)
    {
        api.MapGet("/records", (ClaimsPrincipal user, MySqlConnection db) =>
            db.QueryAsync(Select + " ORDER BY recordDate DESC,id DESC", new { uid = user.Id() }));
        api.MapGet("/records/summary", (ClaimsPrincipal user, MySqlConnection db) => Summary(db, user.Id()));
        api.MapGet("/records/{id:long}", (long id, ClaimsPrincipal user, MySqlConnection db) => Get(db, user.Id(), id));
        api.MapPost("/records", (RecordRequest input, ClaimsPrincipal user, MySqlConnection db) =>
            Save(db, user.Id(), null, input));
        api.MapPut("/records/{id:long}", (long id, RecordRequest input, ClaimsPrincipal user, MySqlConnection db) =>
            Save(db, user.Id(), id, input));
        api.MapDelete("/records/{id:long}", async (long id, ClaimsPrincipal user, MySqlConnection db) =>
            await db.ExecuteAsync("DELETE FROM records WHERE id=@id AND userId=@uid", new { id, uid = user.Id() }) == 1
                ? Results.NoContent() : Results.NotFound());
    }

    private static async Task<IResult> Get(MySqlConnection db, long uid, long id)
    {
        object? item = await db.QuerySingleOrDefaultAsync(Select + " AND id=@id", new { uid, id });
        return item == null ? Results.NotFound() : Results.Ok(item);
    }

    private static async Task<IResult> Save(MySqlConnection db, long uid, long? id, RecordRequest input)
    {
        var errors = new Dictionary<string, string[]>();
        if (!DateOnly.TryParseExact(input.RecordDate, "yyyy-MM-dd", CultureInfo.InvariantCulture,
                DateTimeStyles.None, out var date) || date.Year < 1000 || date > DateOnly.FromDateTime(DateTime.Today))
            errors["recordDate"] = ["Enter today or an earlier date (yyyy-MM-dd)"];
        if (input.Note?.Length > 500) errors["note"] = ["Use up to 500 characters"];
        var value = input.Value;
        var unit = input.RecordType switch
        {
            "SLEEP" when value is > 0 and <= 24 && input.SleepKind is "MAIN" or "NAP" => "h",
            "EXERCISE" when value is > 0 and <= 1440 && input.ExerciseType is
                "WALKING" or "RUNNING" or "CYCLING" or "SWIMMING" or "GYM" or "YOGA" or "BALL" or "OTHER" => "min",
            "WATER" when value is > 0 and <= 20000 => "ml",
            "MOOD" when value is >= 1 and <= 5 && value % 1 == 0 => "/ 5",
            _ => null
        };
        if (unit == null) errors["value"] = ["Check the type, value and unit"];
        if (errors.Count > 0) return Results.ValidationProblem(errors);

        var args = new
        {
            uid, id, input.RecordType, input.RecordDate, value, unit, input.Note,
            sleepKind = input.RecordType == "SLEEP" ? input.SleepKind : null,
            exerciseType = input.RecordType == "EXERCISE" ? input.ExerciseType : null
        };
        if (id == null)
            id = await db.ExecuteScalarAsync<long>("""
                INSERT INTO records(userId,recordType,recordDate,value,unit,sleepKind,exerciseType,note)
                VALUES(@uid,@recordType,@recordDate,@value,@unit,@sleepKind,@exerciseType,@note);
                SELECT LAST_INSERT_ID()
                """, args);
        else
            await db.ExecuteAsync("""
                UPDATE records SET recordType=@recordType,recordDate=@recordDate,value=@value,unit=@unit,
                    sleepKind=@sleepKind,exerciseType=@exerciseType,note=@note WHERE id=@id AND userId=@uid
                """, args);
        return await Get(db, uid, id.Value);
    }

    public static async Task<Week> Summary(MySqlConnection db, long uid)
    {
        var today = DateTime.Today;
        var rows = await db.QueryAsync("""
            SELECT recordDate,recordType,value,sleepKind FROM records
            WHERE userId=@uid AND recordDate BETWEEN @start AND @today
            """, new { uid, start = today.AddDays(-6), today });
        var byDate = rows.ToLookup(r => (DateTime)r.recordDate);
        var days = Enumerable.Range(-6, 7).Select(offset =>
        {
            var date = today.AddDays(offset);
            var entries = byDate[date];
            double Total(string type, string? kind = null) => entries
                .Where(r => r.recordType == type && r.sleepKind == kind).Sum(r => (double)r.value);
            return new Day(date.ToString("yyyy-MM-dd"), Total("SLEEP", "MAIN"), Total("SLEEP", "NAP"),
                Total("EXERCISE"), Total("WATER"),
                entries.Where(r => r.recordType == "MOOD").Average(r => (double?)r.value));
        }).ToArray();
        var sleep = days.Select(d => d.SleepHours).Where(v => v > 0).ToArray();
        var water = days.Select(d => d.WaterMl).Where(v => v > 0).ToArray();
        double? Mean(double[] values) => values.Length == 0 ? null : Math.Round(values.Average(), 1);
        return new Week(days[0].Date, days[^1].Date, days,
            new Averages(Mean(sleep), sleep.Length, days.Sum(d => d.ExerciseMinutes), Mean(water), water.Length));
    }
}
