package org.firstinspires.ftc.teamcode.opmodes.teleop;

import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

import org.firstinspires.ftc.teamcode.common.localization.PoseEstimate;
import org.firstinspires.ftc.teamcode.core.input.InputManager;
import org.firstinspires.ftc.teamcode.robots.teamA.TeamARobot;
import org.firstinspires.ftc.teamcode.robots.teamA.TeamARobot.FirstStartHive;

/**
 * Team A's MQ2 iterative TeleOp for four-wheel mecanum drive.
 *
 * <p>This OpMode maps gamepad input to Team A's public robot API. The robot and drivetrain
 * subsystem own the drive behavior and hardware access.</p>
 */
@TeleOp(name = "Team A Mecanum Drive MQ2", group = "Team A")
public class TeamATeleOpMQ2 extends OpMode {
    private static final double TRIGGER_DEADZONE = 0.05;

    private TeamARobot robot;
    private InputManager driverInput;
    private TeamADpadInputManager dpadInput;
    private TeamADpadInputManager hiveInput;
    private String intakeRequestStatus = "Not requested";
    private boolean aimButtonPressed;

    @Override
    public void init() {
        telemetry.addLine("Keep the robot still while Pinpoint calibrates.");
        telemetry.update();
        robot = TeamARobot.forMq2();
        robot.initialize(hardwareMap);
        driverInput = new InputManager(gamepad1);
        dpadInput = new TeamADpadInputManager(gamepad1);
        hiveInput = new TeamADpadInputManager(gamepad2);

        publishAimTelemetry();
        telemetry.update();
    }

    @Override
    public void init_loop() {
        robot.updateMq2OdometryDuringInit();
        publishAimTelemetry();
        telemetry.update();
    }

    @Override
    public void start() {
        driverInput.update();
        dpadInput.update();
        hiveInput.update();
        robot.resetFlowerRampServo();
        robot.enableManualDrive();
    }

    @Override
    public void loop() {
        driverInput.update();
        dpadInput.update();
        hiveInput.update();
        selectHiveFromDpad();

        if (driverInput.wasAJustPressed()) {
            aimButtonPressed = true;
        }
        if (driverInput.wasAJustReleased() && aimButtonPressed) {
            robot.toggleHiveAimLock();
            aimButtonPressed = false;
        }

        if (dpadInput.wasLeftJustReleased()) {
            boolean accepted = robot.toggleIntakeLoop();
            intakeRequestStatus = accepted
                    ? "Accepted"
                    : "Blocked: outtake launching or robot holds 4 pieces";
        }

        if (!robot.isIntakeLoopActive()) {
            if (driverInput.wasRightBumperJustReleased()) {
                robot.cyclePollenOuttakeMode();
            }
            if (driverInput.wasLeftBumperJustReleased()) {
                robot.cycleNectarOuttakeMode();
            }

            double intakePower = driverInput.getRightTrigger();
            if (intakePower > TRIGGER_DEADZONE) {
                robot.startIntake(intakePower);
            } else {
                robot.stopIntake();
            }
        }

        boolean manualControlsAllowed = !robot.isIntakeLoopActive();
        double midtakePower = driverInput.getLeftTrigger();
        robot.setManualMidtakePower(manualControlsAllowed && midtakePower > TRIGGER_DEADZONE
                ? midtakePower : 0.0);
        robot.setPollenLaunchFeedActive(manualControlsAllowed && driverInput.isBHeld());
        robot.setNectarLaunchFeedActive(manualControlsAllowed && driverInput.isXHeld());
        robot.setManualNectarServoActive(manualControlsAllowed && driverInput.isYHeld());

        if (dpadInput.wasUpJustPressed()) {
            robot.moveFlowerRampServoToSecondPosition();
        } else if (dpadInput.wasDownJustPressed()) {
            robot.resetFlowerRampServo();
        }

        robot.drive(driverInput.getLeftStickY(), -driverInput.getLeftStickX(),
                driverInput.getRightStickX());
        robot.update();
        publishDriveTelemetry();
    }

    @Override
    public void stop() {
        if (robot != null) {
            robot.stop();
        }
    }

    private void selectHiveFromDpad() {
        if (hiveInput.wasLeftJustPressed()) {
            robot.selectMq2Hive(FirstStartHive.HIVE_1);
        } else if (hiveInput.wasRightJustPressed()) {
            robot.selectMq2Hive(FirstStartHive.HIVE_2);
        } else if (hiveInput.wasUpJustPressed()) {
            robot.selectMq2Hive(FirstStartHive.HIVE_3);
        } else if (hiveInput.wasDownJustPressed()) {
            robot.selectMq2Hive(FirstStartHive.HIVE_4);
        }
    }

    private void publishDriveTelemetry() {
        publishAimTelemetry();
        telemetry.addData("Drive State", robot.getDriveStateName());
        telemetry.addData("Forward", robot.getRequestedForward());
        telemetry.addData("Strafe", robot.getRequestedStrafe());
        telemetry.addData("Rotate", robot.getRequestedRotate());
        telemetry.addData("Front Left Power", robot.getFrontLeftMotorPower());
        telemetry.addData("Front Right Power", robot.getFrontRightMotorPower());
        telemetry.addData("Rear Left Power", robot.getRearLeftMotorPower());
        telemetry.addData("Rear Right Power", robot.getRearRightMotorPower());
        telemetry.addData("Intake State", robot.getIntakeStateName());
        telemetry.addData("Intake Available", robot.isIntakeAvailable());
        telemetry.addData("Intake Loop", robot.getIntakeLoopStateName());
        telemetry.addData("Intake Request", intakeRequestStatus);
        telemetry.addData("Game Pieces", robot.getGamePieceCount());
        telemetry.addData("Pollen Count", robot.getPollenCount());
        telemetry.addData("Nectar Count", robot.getNectarCount());
        telemetry.addData("Intake Detection", robot.getIntakeSensorDetectionName());
        telemetry.addData("Intake Sensor Hue", robot.getIntakeSensorHueDegrees());
        telemetry.addData("Intake Sensor Saturation", robot.getIntakeSensorSaturation());
        telemetry.addData("Intake Sensor Value", robot.getIntakeSensorValue());
        telemetry.addData("Intake Sensor Distance cm", robot.getIntakeSensorDistanceCm());
        telemetry.addData("Pollen Detection", robot.getPollenSensorDetectionName());
        telemetry.addData("Pollen Sensor Hue", robot.getPollenSensorHueDegrees());
        telemetry.addData("Pollen Sensor Saturation", robot.getPollenSensorSaturation());
        telemetry.addData("Pollen Sensor Value", robot.getPollenSensorValue());
        telemetry.addData("Pollen Sensor Distance cm", robot.getPollenSensorDistanceCm());
        telemetry.addData("Pollen Outtake State", robot.getPollenOuttakeStateName());
        telemetry.addData("Nectar Outtake State", robot.getNectarOuttakeStateName());
        telemetry.addData("Vision State", robot.getVisionStateName());
        telemetry.addData("Vision Available", robot.isVisionAvailable());
        telemetry.update();
    }

    private void publishAimTelemetry() {
        telemetry.addData("Pinpoint", robot.getMq2OdometryStatus());
        telemetry.addData("Selected hive", robot.getSelectedMq2Hive());
        telemetry.addData("Hive aim lock", robot.isHiveAimLocked() ? "ON" : "OFF");
        PoseEstimate pose = robot.getMq2Pose();
        if (pose.isAvailable()) {
            telemetry.addData("Pedro pose (in, deg)", "%.2f, %.2f, %.1f",
                    pose.getXInches(), pose.getYInches(), Math.toDegrees(pose.getHeadingRadians()));
        }
    }
}
