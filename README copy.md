# Smart Campus Hub

A role-based Java 17 Swing desktop application for a college. It generates a clash-free weekly
timetable automatically, using backtracking search with 7 pluggable constraints. It also runs the daily
workflow around the timetable: manual edits with undo/redo, room bookings with approval, notices,
attendance with 75% shortage alerts, exam scheduling, a room utilization chart, an audit log and CSV export.


## Commands

Run these from the project root:

```bash
./build.sh   # compile src/ into out/ and package SmartCampusHub.jar
./run.sh     # start the app (creates data/ and exports/ next to the scripts)
./test.sh    # download the JUnit console jar if missing, compile src/ + test/, run all tests headless
```

`test.sh` needs network access the first time, to download
`lib/junit-platform-console-standalone-1.10.2.jar` (it uses `wget`, or `curl` if `wget` is missing).
That jar is the only external file the project uses.

If you copied the project from Windows and a script fails with `bad interpreter` or `$'\r'`, fix the
line endings and permissions once:

```bash
sed -i 's/\r$//' *.sh && chmod +x *.sh
```

## GUI on WSL

Swing windows need a display. On WSL they appear through **WSLg**, which comes with Windows 11 and
up-to-date Windows 10 (run `wsl --update` in Windows if no window shows up). If `./run.sh` reports
`HeadlessException` or `Can't connect to X11 window server`, WSLg is not active. Check with
`echo $DISPLAY`: it should print something like `:0`.

The tests never open a window and run with `-Djava.awt.headless=true`.

In VS Code (with the Java extension pack), `.vscode/launch.json` provides a **Smart Campus Hub** launch
configuration that runs `com.campus.hub.Main` with the project root as the working folder.

## Demo logins

All demo accounts use the password **`pass123`**.

| Username | Role | Notes |
|---|---|---|
| `admin` | Admin | all 7 tabs |
| `faculty1` ... `faculty5` | Faculty | faculty3 is unavailable on Fridays; faculty5 is unavailable Monday P1-P2 |
| `student1` ... `student9` | Student | student1-3 in CS-2A, student4-6 in CS-2B, student7-9 in EE-2A |

The demo data is created on first run: 5 teachers, 6 rooms, 3 groups, 9 courses and 29 weekly sessions.
To start again from scratch, delete the `data/` folder.

## Suggested demo flow

1. Log in as `admin`. On the Timetable tab, click **Generate**. A progress dialog appears and the
   29 sessions are placed with no clashes.
2. Double-click a class (or click **Edit class**) and move it onto a busy slot. A dialog lists the
   broken rules and the grid stays unchanged. Make a legal move, then use **Undo** and **Redo**.
3. Click **Stress test** to see the failure path: the input cannot fit into the week, so the search
   stops at its step limit and names the hardest session. **Cancel** also works while it runs.
4. Log out and log in as `faculty1`. On Bookings, request a room. On Attendance, untick a student and
   click **Save attendance**.
5. Log in as `admin` again. The notification badge shows the booking request. Approve it on Bookings,
   then look at the Exams, Utilization and Audit tabs.
6. Log in as `student1`. Attendance is red under 75%, and the bell shows the shortage alert.

## Project layout

```
build.sh run.sh test.sh   build / run / test scripts
src/com/campus/hub/       main code: model, constraint, engine, command, event,
                          service, storage, exception, util, gui, Main.java
test/com/campus/hub/      JUnit 5 tests (constraint, engine, command, service, SmokeTest)
lib/                      JUnit console launcher (downloaded by test.sh)
data/                     *.dat files + audit.log (created at runtime)
exports/                  CSV exports (created at runtime)
```
