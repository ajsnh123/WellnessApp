# Author: Chen Qijiang
"""Integration check. Use only with a test database and local Ollama."""
import datetime
import json
import secrets
import sys
import urllib.error
import urllib.request

base = (sys.argv[1] if len(sys.argv) > 1 else "http://localhost:5000") + "/api/"
token = ""

def call(path, data=None, method=None, status=200):
    headers = {"Content-Type": "application/json"}
    if token:
        headers["Authorization"] = "Bearer " + token
    body = json.dumps(data).encode() if data is not None else None
    request = urllib.request.Request(base + path, body, headers, method=method)
    try:
        response = urllib.request.urlopen(request, timeout=65)
    except urllib.error.HTTPError as error:
        response = error
    with response:
        raw = response.read()
        assert response.status == status, (path, response.status, raw)
        return json.loads(raw) if raw else None

def account():
    auth = dict(username="test_" + secrets.token_hex(5), password=secrets.token_hex(10))
    call("auth/register", auth)
    call("auth/register", auth, status=409)
    call("auth/login", dict(auth, password="wrong"), status=401)
    return call("auth/login", auth)["token"]

token = account()
assert call("agent/analyse", {})["tools"] == ["getWeek"]
goals = call("goals")
assert len(goals) == 3
call("goals", goals, "PUT")
prefs = call("preferences")
today = datetime.date.today()
entry = dict(recordType="SLEEP", sleepKind="MAIN", value=5, recordDate=str(today))
assert "value" in call("records", dict(entry, value=-1), status=400)["errors"]
for day in range(3):
    entry["recordDate"] = str(today - datetime.timedelta(days=day))
    item = call("records", entry)
    assert item["recordDate"] == entry["recordDate"]
path = "records/" + str(item["id"])
assert call(path, dict(entry, value=6), "PUT")["value"] == 6
assert call(path)["value"] == 6
assert len(call("records")) == 3
week = call("records/summary")
assert len(week["days"]) == 7 and week["averages"]["sleepHours"] == 5.3
for kind, value in [("WATER", 250), ("WATER", 500), ("EXERCISE", 30), ("MOOD", 4), ("MOOD", 2), ("SLEEP", 1)]:
    data = dict(recordType=kind, recordDate=str(today), value=value)
    if kind == "EXERCISE":
        data["exerciseType"] = "WALKING"
    if kind == "SLEEP":
        data["sleepKind"] = "NAP"
    call("records", data)
day = call("records/summary")["days"][-1]
assert day["waterMl"] == 750 and day["exerciseMinutes"] == 30 and day["mood"] == 3
assert day["napHours"] == 1 and day["sleepHours"] == 5
call("goals", [dict(goalType="EXERCISE", targetValue=30, active=True)], "PUT")
print("Account, goals, records and weekly summary passed", flush=True)
answer = call("chat", {"message": "How can I build a better bedtime routine?"})
history = call("chat/history")
assert history[-1]["content"] == answer["reply"] and history[-1]["id"] == answer["id"]
assert history[0]["role"] == "USER"
print("Ollama chat and history passed", flush=True)
run = call("agent/analyse", {})
print(run, flush=True)
owner = token
token = account()
call(path, status=404)
assert not call("chat/history")
assert not call("pending-actions")
token = owner
assert "5.3 h/night (3 of 7 nights)" in run["summary"]
assert run["pendingActionIds"]
action = "pending-actions/" + str(call("pending-actions")[0]["id"])
assert not call("reminders")
call(action + "/approve", {})
call(action + "/approve", {}, status=404)
call("reminders/" + str(call("reminders")[0]["id"]), method="DELETE", status=204)
prefs["allowAutoReminders"] = True
call("preferences", prefs, "PUT")
auto = call("agent/analyse", {})
assert auto["createdReminderIds"]
call("reminders/" + str(auto["createdReminderIds"][0]), method="DELETE", status=204)
prefs["reminderWindowEnd"] = "18:00"
call("preferences", prefs, "PUT")
late = call("agent/analyse", {})
assert late["pendingActionIds"] and not call("reminders")
call("pending-actions/" + str(late["pendingActionIds"][0]) + "/reject", {})
assert not call("pending-actions") and not call("reminders")
print("Approval, automatic reminder, time window and rejection passed")
call("goals", [dict(goalType="SLEEP", targetValue=5, active=True)], "PUT")
met = call("agent/analyse", {})
assert met["tools"] == ["getWeek", "getGoals"]
assert not call("pending-actions") and not call("reminders")
print("Goal met without a new reminder")
call(path, method="DELETE", status=204)
call("auth/logout", {}, status=204)
call("records", status=401)
print("User isolation, deletion and logout passed")
