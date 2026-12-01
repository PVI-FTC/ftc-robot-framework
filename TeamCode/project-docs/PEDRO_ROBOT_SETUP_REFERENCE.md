# Team A Pedro Pathing 3.0 Setup and Tuning Guide

This is the clean setup procedure for the current Team A robot. It follows the official Pedro
Pathing 3 documentation and the repository's pinned Pedro RevHub `3.0.2` and tuning `1.0.1`
dependencies. Earlier Team A Pedro constants, tuning results, and paths are not inputs to this
procedure.

## Known hardware facts

- Drivetrain: four-wheel mecanum.
- Odometry computer: one goBILDA Pinpoint, configured as `pinpointDevice`.
- Odometry pods: two goBILDA 4-Bar Odometry Pods with 32 mm wheels.
- The pod parallel with the chassis must connect to Pinpoint X.
- The lateral pod must connect to Pinpoint Y.

Motor names, motor directions, pod directions, pod offsets, and all Foresight values must be
confirmed or generated during this new tuning run. Do not copy them from old Team A Pedro files.

## Current repository state

The repository is ready for combined verification in phase 4.

- Pedro runtime follower creation fails closed in `pedro/Constants.java`.
- The old Team A Pedro diagnostic and path selector are disabled.
- Fresh Mecanum, Pinpoint, and Foresight AutoTune output is installed in `pedro/Constants.java`.
- The AutoTune **Tests** procedure uses all three configs to construct its verification follower.
  The Mecanum, Pinpoint, and Foresight tuners remain available for reruns.
- No old Team A path or tuning value is accepted as current.

Do not re-enable runtime pathing until every phase below is complete.

## Safety setup for every powered test

1. Have an approved adult supervise.
2. Name one person who will operate Driver Station STOP.
3. Keep everyone out of the robot's travel area.
4. Start direction checks with the drivetrain raised securely so the wheels cannot move the robot.
5. Put the robot on the floor only when the procedure explicitly requires translation or rotation.
6. Use a measured, open test area. Several Foresight procedures move 12–48 inches and may coast
   beyond the requested distance.
7. Stop immediately for reversed motion, unstable oscillation, snagged pod cables, or loss of
   control.

## Phase 0: verify installation and wiring

1. In the Driver Station robot configuration, confirm the Pinpoint device name is exactly
   `pinpointDevice`, including capitalization.
2. Connect the Pinpoint to a Control Hub I2C port other than port 0. Pedro's documentation warns
   that port 0 is used by the Control Hub's built-in IMU.
3. Mount the Pinpoint sticker/port side up.
4. Trace the forward pod cable to Pinpoint X and the lateral pod cable to Pinpoint Y.
5. Verify both pods are the goBILDA 4-Bar 32 mm model.
6. In Android Studio, sync Gradle and build/upload the Robot Controller app.
7. Connect the computer running the browser to the Robot Controller Wi-Fi network.
8. Open `http://192.168.43.1:10158`. This is the Pedro AutoTune page hosted by the robot.

If the page does not open, confirm the app containing the tuning dependency is installed and
running, the browser computer is on the Robot Controller network, and the address uses `http` and
port `10158`.

## Phase 1A: Mecanum AutoTune

The current `Tuning.java` already registers `MecanumTuner`.

1. Securely raise the drivetrain.
2. Open AutoTune and select **Mecanum Procedure**.
3. Enter each motor's exact Driver Station hardware-map name in its physical location: front left,
   back left, front right, and back right. Read the names from the active robot configuration; do
   not copy old Pedro constants.
4. Submit the names.
5. For each wheel, AutoTune displays the intended spin direction and powers one motor. Watch that
   wheel from the orientation shown by the procedure.
6. Answer whether the wheel actually spun in the displayed direction. Repeat for all four motors.
7. Open AutoTune's **Java** tab when the procedure finishes.
8. Copy the complete generated `MecanumConfig` block and save it without editing its directions.
9. If Team A wants Pedro manual TeleOp braking later, add `c.manualBrakeMode.set(true)` as the
   official Mecanum page describes. It is not required for autonomous tuning.

## Phase 1B: Pinpoint AutoTune

The current `Tuning.java` already registers `PinpointTuner`.

1. Open AutoTune and select **Pinpoint Procedure**.
2. Enter hardware-map name `pinpointDevice`.
3. Select **FOUR_BAR**. Do not select Swing Arm or Custom. The known goBILDA pod type supplies the
   encoder resolution, so the Custom Resolution Identification step should not appear.
4. For Forward Direction Identification, push the robot straight forward, then stop the tuning
   OpMode as instructed. AutoTune determines the X-pod direction.
5. For Strafe Direction Identification, push the robot straight left, then stop the OpMode.
   AutoTune determines the Y-pod direction. Left—not right—is required by the official procedure.
6. For Offsets Identification, rotate the robot exactly 180 degrees counterclockwise about the
   robot's center of rotation, then stop the OpMode. Do not translate while rotating.
7. Open the **Java** tab and copy the complete generated `PinpointConfig` block.
8. Confirm the output contains `pinpointDevice`, `goBILDA_4_BAR_POD`, generated X/Y directions,
   generated X/Y offsets, and inch units.

Do not hand-edit a sign merely because it differs from an old value. Validate it in phase 2.

## Repository checkpoint after phase 1

Completed: both complete Java blocks were reviewed and installed. Runtime pathing remains locked,
but the official driving/localization Tests procedure and Foresight tuner are now registered.

## Phase 2: drivetrain and localization verification

After the two generated blocks are installed, build/upload again and open AutoTune.

1. Select **Tests Procedure → Driving** with the drivetrain raised first. Confirm forward, left,
   and counterclockwise requests produce the expected mecanum patterns and STOP removes power.
2. Put the robot on the floor in a marked test area.
3. Select **Tests Procedure → Odometry Test**. Pedro recommends this automated forward, left, and
   counterclockwise check after localizer tuning.
4. If it reports a problem, use **Localization** for manual movement or **Pose** for pose telemetry.
5. Confirm pushing forward increases X, pushing left increases Y, and rotating counterclockwise
   increases heading.
6. Repeat with measured 24-inch forward and left moves and a measured rotation. Record actual and
   reported distances, heading, and return-to-start error.

Do not begin Foresight tuning until signs, scale, offsets, and repeatability are acceptable.

## Phase 3: Foresight AutoTune

After the tuned Mecanum and Pinpoint configs are installed, register the official Foresight tuner
with those exact configs. Build/upload, open AutoTune, select **Foresight Procedure**, and run:

1. Forward Velocity Identification (the robot may coast beyond the entered distance).
2. Strafe Velocity Identification (moves left and may coast beyond the distance).
3. Forward Deceleration Identification.
4. Strafe Deceleration Identification.
5. Heading Braking Identification (spins back and forth).
6. Heading Tuner (rotates for a few seconds).
7. Forward Braking Identification (repeated forward/brake/return runs).
8. Strafe Braking Identification (repeated left/brake/return runs).
9. Forward Translational Tuner (about 12–24 inches; also finds coast/brake feedforward).
10. Strafe Translational Tuner (the corresponding lateral tuning).
11. Open the **Java** tab and copy the complete generated `ForesightConfig`. Do not combine it with
    old Pedro 2 or earlier Pedro 3 values.

## Phase 4: combined verification

Upload the build with the generated Foresight output installed. AutoTune constructs its own
verification follower from the three generated configs.

1. Build/upload and select **Tests Procedure**.
2. Repeat **Odometry Test**.
3. Run **Hold Test** and observe settling. If checking disturbance recovery, stop before
   approaching the robot and use a supervised test method that keeps people clear of its motion.
4. Run **Line Test** in an open area. Its default is a continuous 48-inch forward/back path; STOP
   ends it.
5. Run **Curve Test** and **Interpolation Test** after Line Test is stable. Select each one from
   the **Test** dropdown. Press Driver Station STOP between runs and reset the physical start pose.
6. Record endpoint error, overshoot, oscillation, drift, and STOP/cancel behavior.
7. Only after these checks pass should Team A's runtime/path-following gates be reopened.

## Phase 5: make the first path in the official Visualizer

Use `https://visualizer.pedropathing.com/` only after tuning is accepted.

1. Measure the robot's full bumper-to-bumper width and length. Enter those dimensions in robot
   settings; do not reuse an old footprint.
2. Choose the current FTC field image and verify a 141.5 by 141.5 inch field.
3. Set **Starting Point** X, Y, and heading to the real autonomous placement in Pedro coordinates.
4. Add one straight path with an endpoint 12–24 inches directly ahead and the same heading. Name
   it `Team A First Line`.
5. Select the path and enter endpoint X/Y numerically rather than relying only on dragging.
6. Choose constant heading to preserve orientation or linear heading to interpolate start-to-end.
   With no interpolation, Pedro paths default to tangential heading.
7. Play and scrub the timeline. Check boundaries, bumper clearance, heading, and travel direction.
8. Save/export the `.pp` project so the editable design is preserved.
9. Copy the generated Pedro 3 Java. Confirm it uses `PoseFactory`, `Paths.line` or `Paths.curve`,
   and the intended interpolation.
10. Adapt it into a new Team A path class. Call it through `TeamAPedroRobot`/`AutoSequence`; the
    OpMode must not access motors, Pinpoint, or the follower directly.
11. Set the exact start pose, update the follower once per robot loop through the subsystem
    lifecycle, and preserve cancellation/STOP.
12. Test at conservative power, then compare measured endpoint pose with the planned endpoint.

## Completion record

| Gate | Required evidence | Result |
| --- | --- | --- |
| Mecanum | Generated names/directions installed; raised-wheel confirmation | Passed: all requested directions worked as planned |
| Pinpoint | `pinpointDevice`, 4-Bar pod, generated directions/offsets | Passed automated X/Y/heading checks |
| Localization | Forward/left/CCW signs and measured moves | Passed: X 23.036 in, Y 24.200 in, 90-degree CCW reported 1.600 rad |
| Foresight | Complete fresh Java output from all procedure stages | Installed |
| Combined tests | Odometry, Hold, Line, Curved, Interpolation, STOP | Pending |
| First path | Saved `.pp`, reviewed Java, measured start/end test | Pending |

## Official references

- [Installation](https://pedropathing.com/docs/pathing/installation)
- [Tuning overview](https://pedropathing.com/docs/pathing/tuning)
- [Mecanum AutoTune](https://pedropathing.com/docs/pathing/tuning/drivetrain/mecanum)
- [Pinpoint AutoTune](https://pedropathing.com/docs/pathing/tuning/localization/pinpoint)
- [Localization verification](https://pedropathing.com/docs/pathing/tuning/localization)
- [Foresight AutoTune](https://pedropathing.com/docs/pathing/tuning/foresight)
- [Constants and follower creation](https://pedropathing.com/docs/pathing/tuning/constants)
- [Combined tests](https://pedropathing.com/docs/pathing/tuning/test)
- [Creating poses](https://pedropathing.com/docs/pathing/guide/pose-creation)
- [Creating paths](https://pedropathing.com/docs/pathing/guide/path-creation)
- [Path API reference](https://pedropathing.com/docs/pathing/reference/api)
- [Official Visualizer](https://visualizer.pedropathing.com/)
