# WellnessApp demonstration

Use synthetic records in a fresh account. Start the API and Ollama before recording. Keep the emulator and server on the same date. Avoid showing passwords, tokens or connection strings.

| Time | What to show | Expected result |
| --- | --- | --- |
| 0–2 min | Register, try a wrong password, sign in, open Insights and select Analyse my week. | Invalid credentials are rejected. A new account gets a logging suggestion and no reminder. |
| 2–5 min | In Records, log MAIN sleep of 5, 5 and 6 hours on three separate recent dates. Add a nap, water, mood and a walk. Edit the amount of water, retrieve yesterday's sleep and delete the walk. | The calendar marks saved days. Home shows 5.3 hours of main sleep. Sleep details show naps separately. |
| 5–7 min | Ask Chat “How can I make my bedtime routine easier to follow?” and reopen it. Show the system prompt in Coach.cs. | The backend uses recent summaries, goals and conversation history. Both messages persist. |
| 7–9 min | Keep automatic reminders off. Run Analyse my week, approve the proposed reminder, then delete it. | A sleep habit is proposed. Only approval makes it appear under My reminders. |
| 9–11 min | Enable automatic reminders in Profile with the default 08:00–22:00 window. Analyse again. Delete the reminder and change the end time to 18:00. Repeat and reject the proposal. | A sleep reminder at 21:00 or 21:30 is first created automatically, then requires approval outside the new window. |
| 11–13 min | Change the sleep goal to 5 hours. Analyse and inspect the tools column in MySQL. | The sleep target is met. No reminder is proposed. The agent skipped the preference and reminder tools. |
| 13–15 min | Log out, sign into a second account, then return to the first. | The second account has separate records. The first account's history is still available. |

For submission, confirm author names with the team. Put the integrated source and video in one archive named after the team. Submit once through Canvas.
