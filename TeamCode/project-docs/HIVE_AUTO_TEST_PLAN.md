# Hive Auto Test Plan

How to take `KimCode/HiveAuto` from "it compiles" to match-ready. None of this has been done yet:
the code has never run on a robot, and its numbers come from CAD or are guesses.

**Before any powered test:** have adult supervision, a clear area, and a named person ready to press
Driver Station STOP. Keep the robot on blocks until step 1 passes.

## Test order

Each step depends on the one before it, except that steps 3 and 4 can happen in either order.

| Step | Run | Do this | It passes when |
|---|---|---|---|
| 1 | Pedro tuner "Tests" | With the robot on blocks, settle the motor directions in `pedro/Constants.java`. `TeleopV1` sets different ones, so only one of them can be right. | Forward, strafe, and turn commands spin the wheels the correct way. |
| 2 | `Hive Auto Red` | With no launcher configured and the Limelight unplugged, run on a real field. | It leaves the wall and parks in the LOADING ZONE, and stops before 29 s. Repeat for Blue. |
| 3 | `Hive Vision Test` | Measure the camera mount, set up an AprilTag pipeline, and put the robot at the viewing spot. Try the HIVE tilted each way. | It reads the tags and the Answer is correct both ways. |
| 4 | `Hive Launcher Test` | Check the motor names, spin up, fire, and fill in the speed table from several measured distances. | It holds speed, feeds 4 balls, and shots land. |
| 5 | `Hive Auto Red` | With the Limelight unplugged and the launcher working, run the preset shot. | Shots land from the preset spot, and it still parks. |
| 6 | `Hive Auto Red` | With everything on, run the full Auto. Then cover the camera for one run. | It aims and hits the raised CELL. With the camera covered, it makes the preset shot. |
| 7 | Both OpModes | Raise the path speed in steps and time full runs using "Stage times" on telemetry. Set the cutoff from those times. | Several runs on each alliance finish parked and motionless before 30 s. |

## Numbers to replace

| Value | File | Where it comes from now |
|---|---|---|
| Motor directions | `pedro/Constants.java` | Unsettled; see step 1 |
| `ROBOT_LENGTH_INCHES` | `HiveField` | FTC maximum size, sets the start position against the wall |
| `headingFeedback` | `pedro/Constants.java` | 2.2, which worked in the harness but isn't tuned. It replaced 205.6, which was tuned before the team found two swapped drive motor wires. Rerun the Heading Tuner once the wiring and directions are settled. Shared by every Pedro OpMode |
| `START_*`, `VIEW_*`, `LAUNCH_X_INCHES`, `CLEAR_OF_FRAME_*`, `PARK_*` | `HiveField` | Worked out from field CAD |
| CELL positions and tag heights | `HiveField` | Field CAD; also check which CELL starts raised |
| `CAMERA_HEIGHT_INCHES`, `CAMERA_TILT_DEGREES`, `CAMERA_FORWARD_INCHES` | `HiveField` | Guesses, including `TeleopV1`'s "CHANGE THIS" values |
| `APRILTAG_PIPELINE`, `LIMELIGHT_NAME` | `KimHiveVision` | From `TeleopV1`; the pipeline's contents are unknown |
| Motor names and directions | `KimLauncher` | From `TeleopV1`'s commented-out code |
| `FEED_*`, `GAP_SECONDS`, `SPEED_TOLERANCE_TICKS_PER_SECOND` | `KimLauncher` | Guesses |
| Distances and speeds | `HiveShotTable` | Guesses |
| `PATH_SPEED_FRACTION` | `HiveAuto` | 0.30 for first runs; raise it in step 7 |
| `RETURN_CUTOFF_SECONDS` | `HiveAuto` | 18 s, from a harness return of about 10 s; set it in step 7 |
| `LOCATE_TIME_LIMIT_SECONDS`, `AIM_*` | `HiveAuto` | Guesses |

## What to watch for

- **Viewing angle:** the tags face mostly downward, so they may be hard to read from a distance. If
  the Limelight can't read them at the viewing spot, move the spot or change the camera tilt. The
  launch spot has to keep the raised tags in the picture too.
- **Aiming:** if the launcher isn't lined up with the camera, shots will miss to one side even when
  the Auto says it's aimed. The code assumes they point the same way.
- **Tip count:** the robot always fires all 4 preloads, and doesn't check for a tip. Once you know how
  many balls tip the HIVE, you can decide whether that should change.
- **Partner robots:** agree with your alliance partner on who goes where, because the Auto doesn't
  look for other robots. It can also end up in the same LOADING ZONE as your partner.
- **Stuck robot:** if the robot is blocked, it won't finish its path. It waits until the cutoff, and
  it stops trying at 29 s.

## Claude Hive Auto

`KimCode/ClaudeKimCode/ClaudeHiveAuto` (Driver Station names `Claude Hive Auto Red` and `Claude Hive
Auto Blue`) is a second Auto for the same robot. It uses the same `HiveField`, `KimHiveVision`,
`HiveCellFinder`, `KimLauncher`, and `HiveShotTable`, so every number in the table above applies to
it too. `HiveAuto` stays as it was.

What it does differently: it looks at the HIVE from the viewing spot, drives to the raised CELL's
launch spot, and aims there. If it sees no tags at the launch spot within 1 s, it fires at the speed
from its field position. It has no 18 s return cutoff. Instead, if it hasn't parked by 26 s, it drives
to the LOADING ZONE at full path speed. That includes restarting a normal-speed return that is still
going at 26 s. It stops at 29.5 s.

Run it through the same test order, using `Claude Hive Auto Red` where the table says `Hive Auto Red`.
Then add this step:

| Step | Run | Do this | It passes when |
|---|---|---|---|
| 8 | `Claude Hive Auto Red` | Hold the robot by hand at the launch spot (or block its path) until about 24 s, then let go. Repeat from the other launch spot and for Blue. | At 26 s "Stage" shows `EMERGENCY_RETURN`, and the robot is parked and motionless before 30 s without hitting a wall. |

Numbers to replace, all in `ClaudeHiveAuto` unless noted:

| Value | Where it comes from now |
|---|---|
| `EMERGENCY_RETURN_SECONDS` | 26 s, from the request. In the harness the longest emergency return took 2.9 s at the placeholder drive speeds, leaving 0.6 s before the hard stop. If the real robot is slower, make this earlier |
| `EMERGENCY_PATH_SPEED_FRACTION` | 1.0. Check on the field that the robot stops without hitting the wall at this speed |
| `HARD_STOP_SECONDS` | 29.5 s |
| `PATH_SPEED_FRACTION` | 0.30 for first runs |
| `LOOK_TIME_LIMIT_SECONDS`, `FIND_TAGS_TIME_LIMIT_SECONDS`, `AIM_*` | Guesses |
| `INTAKE_POWER` (`KimLauncher`) | A guess. Intake in and out aren't used by either Auto yet |
