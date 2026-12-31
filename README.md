# WellnessApp

An Android app for logging sleep, exercise, water and mood, comparing the last 7 days with your goals, and getting AI suggestions based on your records.

The Kotlin client connects to the ASP.NET Core API in `backend/`. The API stores data in MySQL and calls a local Ollama chat model.

## Features

- **Account:** sign up, log in and log out.
- **Home:** 7-day averages for sleep, water and mood, weekly exercise minutes, progress towards your goals, and today's records.
- **Details:** tap a card on Home to see a daily chart, statistics, a short tip and the week's records for that type.
- **Records:** pick a day in the monthly calendar, then add, edit or delete its records.
- **Insights:** ask the AI to analyse your week, approve or reject the actions it proposes, and view or delete reminders.
- **Chat:** ask the AI assistant questions. Open it from Insights.
- **Profile:** set sleep, exercise and water goals, and choose whether the AI may create reminders and during which hours.

## Tech stack

- Kotlin, Android Views with View Binding
- Material Components and Navigation
- Retrofit, OkHttp and Gson
- Kotlin coroutines

The app supports Android 11 (API 30) and later, and targets API 36.

## Getting started

You need:

- A version of Android Studio that supports Android Gradle Plugin 9.5
- Android SDK Platform 37 and JDK 25 for the Gradle daemon
- An emulator or device running Android 11 or later
- .NET 11 SDK, MySQL 8 and Ollama on the development computer
- The emulator and API host using the same local date for the seven-day window

Steps:

1. Open the integrated project folder in Android Studio.

2. Wait for the Gradle sync to finish.
3. Start the backend as described below.
4. Run the `app` configuration on an emulator.

To build a debug APK from the command line:

```bash
./gradlew assembleDebug
```

On Windows, use `gradlew.bat assembleDebug`.

### Backend setup

From MySQL, create a dedicated database and local application account. Replace the password placeholder with a new password. The API creates its tables from `backend/schema.sql` at startup.

```sql
CREATE DATABASE wellness CHARACTER SET utf8mb4;
CREATE USER 'wellness_app'@'localhost' IDENTIFIED BY '<your password>';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, REFERENCES ON wellness.* TO 'wellness_app'@'localhost';
```

Start Ollama, then run these commands in PowerShell from the project root. Skip the pull if `ollama list` already includes the model. Use an account with access only to the dedicated database.

```powershell
ollama pull qwen3:4b
$credential = Get-Credential -UserName wellness_app -Message 'Enter the local MySQL password'
$db = [System.Data.Common.DbConnectionStringBuilder]::new()
$db['Server'] = 'localhost'
$db['Database'] = 'wellness'
$db['User ID'] = $credential.UserName
$db['Password'] = $credential.GetNetworkCredential().Password
$env:ConnectionStrings__Wellness = $db.ConnectionString
dotnet run --project backend --urls http://localhost:5000
```

Keep the terminal open. Register an account in the app. JWTs expire after 12 hours, on successful logout or when the backend restarts. Passwords use ASP.NET Identity password hashing. Keep the local HTTP setup for emulator testing and use HTTPS before deploying beyond the host.

Ollama defaults to `http://localhost:11434/` and `qwen3:4b`. Override `Ollama__Url` or `Ollama__Model` before startup if needed. The model must support JSON schema output and disabling thinking. Chat sends the question, up to six previous messages, weekly statistics and goals to the model. It does not include user credentials or record notes. Chat uses a system prompt for general wellness guidance. No RAG corpus is required.

### Weekly analysis

Insights ? Analyse my week starts a review. The server reads seven days of records and checks active goals when records exist. Main sleep and water use averages over logged days. Naps are separate. Exercise uses the weekly total. Multiple mood entries on a day are averaged.

- No records or no eligible shortfall means no reminder. Sleep and water require at least three logged days. Exercise requires a positive weekly total below target.
- For eligible goals, Ollama selects a habit from an allowed list. The server calculates the displayed numbers, checks current preferences and either creates an in-app reminder or requests approval. It allows one outstanding reminder per goal. There are no background notifications.
- The API stores the summary and tool names in `analyses`. Inspect `SELECT id, tools, summary FROM analyses ORDER BY id DESC LIMIT 5;` in the demo database to show how execution differs between runs.

### Verification

Use a separate test database. These checks create accounts and records. With the test API and Ollama running, open a second PowerShell terminal.

```powershell
python backend/smoke.py http://localhost:5000
$env:WELLNESS_TEST_URL = 'http://localhost:5000/'
.\gradlew.bat assembleDebug testDebugUnitTest --rerun-tasks
```

The Python script checks all four record types, validation, weekly totals, account isolation, real chat, approvals, reminder timing and logout. The optional JVM test calls the API using the app's Retrofit interface and Gson models. It skips when the URL is absent.

### Server address

The app connects to `http://10.0.2.2:5000/`, which is how the Android emulator reaches port 5000 on your computer. To use a physical device or another server, change both of these:

- `BASE_URL` in `app/src/main/java/com/example/wellnessapp/network/RetrofitClient.kt`
- The allowed domain in `app/src/main/res/xml/network_security_config.xml`, if the server uses plain HTTP

## Demonstration

See [DEMO.md](DEMO.md) for a timed walkthrough of the required features and the different reminder decisions.

## Project structure

```text
backend/         ASP.NET Core endpoints, MySQL schema, Ollama and integration checks
app/src/main/java/com/example/wellnessapp/
├── *Activity.kt     Login, sign-up, main, record editing, details and chat screens
├── ui/              Tab fragments, list adapters and formatting helpers
├── network/         Retrofit API, HTTP client and auth interceptor
├── model/           Request and response models
└── data/            Login session storage
```
