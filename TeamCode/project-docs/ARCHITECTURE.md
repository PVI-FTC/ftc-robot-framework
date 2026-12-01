# PVI-FTC Baseline Software Architecture
## Purpose

PVI-FTC Codex Sequential Repository Build — Master Instructions

PVI-FTC | Editable master guide

This document defines the intended architecture for the shared PVI-FTC baseline. It records design
intent. TeamCode/project-docs/IMPLEMENTATION_STATUS.md records what has actually been implemented.
## Design goals
- Support Teams A, B, and C in one FTC SDK repository.
- Share framework and mechanism behavior when it is genuinely common.
- Allow each robot team to extend or replace hardware and mechanisms without copying the whole
  framework.
- Use finite-state machines for drive, intake, and vision subsystems.
- Support both TeleOp and non-blocking autonomous control.
- Keep the first implementation understandable to beginning Java students.
## Intended package map
core.fsm
- State
- Transition
- FSM
  core.robot
- Subsystem
- Robot
  core.input
- InputManager
  core.util
- RumbleManager
  common.hardware
- DriveHardware
- IntakeHardware
- VisionHardware
- RobotHardware
  common.subsystems.drive
- DriveSubsystem and drive states
  common.subsystems.intake
- IntakeSubsystem and intake states
  common.subsystems.vision
- VisionSubsystem and vision states
  common.autonomous
- AutoStep
- AutoSequence
- beginner-readable timed steps
  robots.teamA
  robots.teamB
  robots.teamC
- robot composition and team-specific extensions
  - opmodes.teleop
  - opmodes.autonomous
  - opmodes.testing
- FTC SDK entry points only
## Dependency direction
OpMode
-> Robot public API
-> Subsystem
-> FSM
-> State
-> Hardware wrapper
-> FTC SDK hardware
Dependencies should point downward. Lower layers must not depend on higher layers.
## TeleOp control path
Gamepad
-> InputManager
-> OpMode maps controls to public Robot methods
-> Subsystem request methods
-> FSM transition
-> active State behavior
-> Hardware wrapper
-> FTC SDK hardware
InputManager detects held, pressed, and released controls and exposes axis values. It does not know
TeamARobot and does not manipulate FSMs.

### Gamepad input versus feedback output
- **Control Input (Read-only)**: Reading driver inputs (buttons, sticks, triggers) to command the robot must strictly flow through `InputManager` in TeleOp OpModes (`Gamepad -> InputManager -> OpMode -> Robot public API`). Robots, subsystems, FSMs, states, and hardware wrappers must **never** read gamepad input directly.
- **Feedback Output (Write-only)**: Sending haptic rumble or feedback effects to the gamepad (such as match timer alerts or action confirmation pulses via `RumbleManager` or OpModes calling FTC SDK Gamepad rumble methods) is an **output** to the human driver. Direct gamepad access for haptic/feedback output is permitted and does not violate control input flow boundaries.
## Autonomous control path
AutoSequence
-> active AutoStep
-> public Robot methods
-> Subsystem request methods
-> FSM transition
-> active State behavior
-> Hardware wrapper
Autonomous does not use InputManager. Autonomous must be non-blocking so robot.update() continues
every loop.
## Lifecycle
FTC OpMode init
-&gt; robot and hardware initialization
FTC OpMode start
-&gt; select safe starting behavior

PVI-FTC Codex Sequential Repository Build — Master Instructions

PVI-FTC | Editable master guide

Each FTC loop
-&gt; update InputManager when in TeleOp
-&gt; map controls or update AutoSequence
-&gt; robot.update()
-&gt; subsystem FSM updates
-&gt; telemetry
FTC stop
-&gt; robot.stop()
-&gt; hardware outputs safe
## FSM behavior
- A State has enter(), update(), exit(), and getName().
- A Transition identifies source state, target state, and a Boolean condition.
- FSM evaluates transitions for the current state in deterministic insertion order.
- At most one transition fires in one update cycle.
- A state does not read gamepads or HardwareMap.
## Hardware policy
- Drive motors are required for Team A baseline drive and fail with a clear initialization error
  when missing.
- Intake and vision are optional during early testing and must fail safely without disabling
  drivetrain operation.
- Hardware names are centralized in wrappers.
- Hardware wrappers do not contain gamepad, FSM, or autonomous logic.
## Shared versus team-specific code
Shared packages contain behavior that can be used without assuming one team’s mechanism geometry or
wiring. Team-specific composition, mappings, constants, wrappers, or replacement subsystem
implementations belong under robots.teamA, robots.teamB, or robots.teamC.
## Deferred features
The baseline intentionally defers:
- a general command scheduler;
- parallel autonomous actions;
- subsystem resource locking;
- IMU heading correction;
- encoder or trajectory driving;
- AprilTag or OpenCV processing;
- dependency injection;
- event buses;
- simulation frameworks.
  A Scheduler should be introduced only when commands, cancellation, parallel execution, subsystem
  requirements, and default behaviors create a demonstrated need.

## Pedro 3 localization and pathing pilot
This section records the current design and safety boundaries for the Pedro Pathing pilot.
`IMPLEMENTATION_STATUS.md` remains the record of code that actually exists.

### Current clean-retune state
- Team A's earlier Pedro constants, tuning acceptance, and paths are not valid inputs to the new
  setup. Runtime follower creation and the old diagnostic/path-selector OpModes remain fail-closed
  until new Pedro 3 Mecanum, Pinpoint, and Foresight AutoTune output is physically generated and
  verified.
- The only accepted Pinpoint facts before AutoTune are the hardware-map name `pinpointDevice` and
  two goBILDA 4-Bar Odometry Pods with 32 mm wheels. Offsets and encoder directions are measured
  outputs, not architectural defaults.

### Team-selectable composition
- The existing `TeamARobot` remains the simple Team A robot and continues to use the shared baseline drivetrain.
- The separate `TeamAPedroRobot` is the Team A pilot composition. Other teams remain free to keep the simple robot or later provide their own team-specific pathing composition.
- Vendor classes such as Pedro `Follower`, `Path`, `PathChain`, and `Pose` stay in the selected team package. Common Robot, subsystem, autonomous, and localization APIs remain vendor-neutral.

### Ownership and dependencies
```text
Pathing OpMode
-> TeamAPedroRobot public API
-> neutral drive/path request seam
-> drive subsystem FSM and team-specific Pedro controller
-> Pedro follower, Pinpoint, and the four pilot drive motors
```
- This flow continues to point downward. OpModes do not access motors, Pinpoint, `HardwareMap`, or the follower directly.
- The Pedro pilot composition will be the only owner of its four drive motors and Pinpoint device. It must not also initialize those motors through the existing `DriveHardware` composition.
- Manual drive, following a path, cancellation, and stop will be requested through the Robot public API. The drive FSM will select one active mode, so two controllers cannot command the same motors.
- The standalone `KimCode/TeleopV1` entry point is intentionally separate from `TeamAPedroRobot` and
  `TeamAPedroPathStep`; it uses the Pedro 3 follower through its own private controller and maps
  gamepad input through `InputManager`.

### KimCode Hive Auto exception
The team approved this exception for `KimCode/HiveAuto` and its helper classes.
- **What it skips:** the OpMode owns its Pedro follower, and its stages are a `switch` rather than
  `AutoSequence` steps. It does not use the Robot, subsystem, or drive FSM layers, or the
  `robots.*` and `opmodes.*` packages.
- **Why:** it is one team's autonomous for one robot, and it needs several things to run at once
  while one clock can interrupt any stage. `AutoSequence` runs one step at a time.
- **Rules it still follows:** no blocking waits or `sleep`, one follower update per loop, one owner
  for each motor, no scheduler, no autonomous control through `InputManager`, and no SDK changes.
- **Safety gate:** nothing in code enforces the path-following gate here, because
  `Constants.create()` does not call `requirePathFollowingReady()`. The team follows it by hand:
  verify localization, motor directions, and stop behavior first, and run powered tests with adult
  supervision and a named Driver Station STOP operator.

### Lifecycle and entry paths
- During pathing robot initialization, team-specific code obtains the required hardware through the allowed hardware boundary and creates the Pedro 3 follower. It uses only inspected hardware configuration.
- The standalone KimCode TeleOp maps gamepad input through `InputManager` and updates its private
  Pedro controller each loop. The Team A autonomous path selector uses `AutoSequence` and the
  `TeamAPedroRobot` public API; autonomous does not use `InputManager`.
- The follower is updated exactly once per loop by the pathing-capable Robot/subsystem lifecycle. It must not use blocking waits, loops, or a new scheduler.
- On cancellation or FTC stop, the active pathing mode must command safe zero drivetrain output before any later motor command is possible.

### Visualization, safety, and deferred decisions
- Path shapes and field layouts will be designed and inspected in an external official visualization tool. The visualizer is not part of the on-robot control loop. Robot telemetry may report pose and path status for observation.
- Do not invent motor names or directions, Pinpoint name, pod type, pod offsets, encoder directions, robot mass, power limits, constraints, gains, or tuning results.
- Physical configuration, localization checks, direction checks, tuning, and any powered path test remain deferred until a real robot is inspected and the required safety gates are satisfied.
- A teacher or approved adult supervises powered tests, with a clear area and a named Driver Station STOP controller.
- A general command scheduler, Ivy, and parallel autonomous actions remain deliberately deferred. The existing non-blocking `AutoSequence` remains the autonomous sequencing mechanism.

### Staged Pedro readiness gates
- Safe initialization may create the Team A follower and Pinpoint localizer from recorded hardware
  facts while the drive FSM remains disabled and commands zero output. This gate does not authorize
  manual driving or path following.
- Restricted manual-drive testing is a separate permission. It stays closed until LP-09 begins with
  the required physical inspection, raised-wheel support, adult supervision, and Driver Station
  STOP plan.
- Path following is a third permission. It stays closed until localization, motor and encoder
  directions, required tuning, constraints, and stop behavior have been physically verified and
  accepted.
- A successful Gradle build proves compilation and packaging only. It does not prove that
  `Constants.create()` has been completed, that hardware names match the robot configuration, or
  that tuning and path accuracy are safe on a physical robot.
