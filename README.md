# WellnessApp

An Android app for logging sleep, exercise, water and mood, comparing the last 7 days with your goals, and getting AI suggestions based on your records.

This repository contains the Android client only. It needs a separate backend, which is not included here, for everything after launch, including signing in.

## Features

- **Account:** sign up, log in and log out.
- **Home:** 7-day averages for sleep, exercise, water and mood, progress towards your goals, and today's records.
- **Details:** tap a card on Home to see a daily chart, statistics, a short tip and the week's records for that type.
- **Records:** pick a day in the monthly calendar, then add, edit or delete its records.
- **Insights:** ask the AI to analyse your week, approve or reject the actions it proposes, and view or delete reminders.
- **Chat:** ask the AI assistant questions. Open it from Insights.
- **Profile:** set sleep, exercise and water goals, and choose whether the AI may create reminders.

## Tech stack

- Kotlin, Android Views with View Binding
- Material Components and Navigation
- Retrofit, OkHttp and Gson
- Kotlin coroutines

The app supports Android 11 (API 30) and later, and targets API 36.

## Getting started

You need:

- A version of Android Studio that supports Android Gradle Plugin 9.5
- Android SDK Platform 37
- An emulator or device running Android 11 or later
- The WellnessApp backend running on port 5000

Steps:

1. Clone the repository and open the folder in Android Studio.

   ```bash
   git clone https://github.com/ajsnh123/WellnessApp.git
   ```

2. Wait for the Gradle sync to finish.
3. Start the backend on your computer.
4. Run the `app` configuration on an emulator.

To build a debug APK from the command line:

```bash
./gradlew assembleDebug
```

On Windows, use `gradlew.bat assembleDebug`.

### Server address

The app connects to `http://10.0.2.2:5000/`, which is how the Android emulator reaches port 5000 on your computer. To use a physical device or another server, change both of these:

- `BASE_URL` in `app/src/main/java/com/example/wellnessapp/network/RetrofitClient.kt`
- The allowed domain in `app/src/main/res/xml/network_security_config.xml`, if the server uses plain HTTP

## Project structure

```text
app/src/main/java/com/example/wellnessapp/
├── *Activity.kt     Login, sign-up, main, record editing, details and chat screens
├── ui/              Tab fragments, list adapters and formatting helpers
├── network/         Retrofit API, HTTP client and auth interceptor
├── model/           Request and response models
└── data/            Login session storage
```
