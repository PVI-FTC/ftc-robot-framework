package org.firstinspires.ftc.teamcode.robots.teamA;

import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.HardwareMap;

import org.firstinspires.ftc.teamcode.common.autonomous.AutonomousRobotControl;
import org.firstinspires.ftc.teamcode.common.hardware.DriveHardware;
import org.firstinspires.ftc.teamcode.common.hardware.RobotHardware;
import org.firstinspires.ftc.teamcode.common.localization.PoseEstimate;
import org.firstinspires.ftc.teamcode.common.subsystems.drive.DriveSubsystem;
import org.firstinspires.ftc.teamcode.common.subsystems.intake.IntakeSubsystem;
import org.firstinspires.ftc.teamcode.common.subsystems.vision.VisionSubsystem;
import org.firstinspires.ftc.teamcode.core.robot.Robot;

/**
 * Team A's robot composition and public drivetrain API.
 *
 * <p>OpModes call this robot's public methods instead of manipulating mechanisms directly. This
 * keeps FTC entry points focused on mapping controls, while the robot and subsystem layers retain
 * responsibility for behavior and hardware access.</p>
 */
public class TeamARobot extends Robot implements AutonomousRobotControl {
    /** MQ2 test poses in the Pedro field frame. */
    public enum Mq2StartPosition {
        TEST_1("Test Starting Position 1", new Pose(55.8, 8.4, Math.toRadians(90))),
        TEST_2("Test Starting Position 2", endPose(TeamAPedroPathRoute.BIOBUZZ_SECOND_TEST_EXIT)),
        TEST_3("Test Starting Position 3", endPose(TeamAPedroPathRoute.BIOBUZZ_THIRD_TEST_EXIT));

        private final String displayName;
        final Pose pose;

        Mq2StartPosition(String displayName, Pose pose) {
            this.displayName = displayName;
            this.pose = pose;
        }

        public String getDisplayName() {
            return displayName;
        }

        private static Pose endPose(TeamAPedroPathRoute exit) {
            return new Pose(exit.getEndXInches(), exit.getEndYInches(), exit.getEndHeadingRadians());
        }
    }

    /** MQ2 hive targets in the Pedro field frame shared by all test starts. */
    public enum FirstStartHive {
        HIVE_1(58, 54),
        HIVE_2(58, 86),
        HIVE_3(84, 54),
        HIVE_4(84, 86);

        final double x;
        final double y;

        FirstStartHive(double x, double y) {
            this.x = x;
            this.y = y;
        }
    }

    private final RobotHardware robotHardware;
    private final TeamAMechanismHardware mechanismHardware = new TeamAMechanismHardware();
    private final DriveSubsystem driveSubsystem;
    private final IntakeSubsystem intakeSubsystem;
    private final VisionSubsystem visionSubsystem;
    private final TeamAOuttakeSubsystem outtakeSubsystem;
    private final TeamAIntakeLoopSubsystem intakeLoopSubsystem;
    private final TeamAMq2Odometry mq2Odometry;
    private final TeamAMq2DriveController mq2DriveController;
    private boolean hardwareInitialized;

    private static final double TELEOP_MAX_INTAKE_POWER = 0.80;

    /** Creates Team A's robot with its geared drivetrain direction configuration. */
    public TeamARobot() {
        this(defaultHardware(1.0));
    }

    /** Creates the standard Team A TeleOp composition with its intake power limit. */
    public static TeamARobot forTeleOp() {
        return new TeamARobot(defaultHardware(TELEOP_MAX_INTAKE_POWER));
    }

    /** Creates the MQ2 composition with Pinpoint and hive aim lock. */
    public static TeamARobot forMq2() {
        return new TeamARobot(defaultHardware(TELEOP_MAX_INTAKE_POWER), new TeamAMq2Odometry());
    }

    private static RobotHardware defaultHardware(double maxIntakePower) {
        return new RobotHardware(new DriveHardware(
                DriveHardware.FRONT_RIGHT_MOTOR_NAME,
                DriveHardware.REAR_LEFT_MOTOR_NAME,
                DriveHardware.FRONT_LEFT_MOTOR_NAME,
                DriveHardware.REAR_RIGHT_MOTOR_NAME,
                DcMotor.Direction.REVERSE,
                DcMotor.Direction.FORWARD,
                DcMotor.Direction.REVERSE,
                DcMotor.Direction.FORWARD),
                new TeamAIntakeHardware(maxIntakePower));
    }

    /**
     * Creates Team A's robot with the supplied hardware composition.
     *
     * @param robotHardware the hardware wrappers owned by this robot
     */
    public TeamARobot(RobotHardware robotHardware) {
        this(robotHardware, null);
    }

    private TeamARobot(RobotHardware robotHardware, TeamAMq2Odometry mq2Odometry) {
        if (robotHardware == null) {
            throw new IllegalArgumentException("Team A robot needs robot hardware.");
        }

        this.robotHardware = robotHardware;
        this.mq2Odometry = mq2Odometry;
        mq2DriveController = mq2Odometry == null ? null
                : new TeamAMq2DriveController(robotHardware.getDriveHardware(), mq2Odometry);
        driveSubsystem = mq2DriveController == null
                ? new DriveSubsystem(robotHardware.getDriveHardware())
                : new DriveSubsystem(mq2DriveController);
        intakeSubsystem = new IntakeSubsystem(robotHardware.getIntakeHardware());
        visionSubsystem = new VisionSubsystem(robotHardware.getVisionHardware());
        outtakeSubsystem = new TeamAOuttakeSubsystem(mechanismHardware);
        intakeLoopSubsystem = new TeamAIntakeLoopSubsystem(intakeSubsystem, mechanismHardware,
                mq2DriveController == null ? null : mq2DriveController::isAimLocked);
        registerSubsystem(driveSubsystem);
        registerSubsystem(intakeLoopSubsystem);
        registerSubsystem(intakeSubsystem);
        registerSubsystem(visionSubsystem);
        registerSubsystem(outtakeSubsystem);
    }

    /**
     * Initializes hardware first, then initializes every registered subsystem once.
     *
     * @param hardwareMap the FTC hardware map supplied by the OpMode
     */
    public void initialize(HardwareMap hardwareMap) {
        if (hardwareInitialized) {
            return;
        }

        robotHardware.initialize(hardwareMap);
        if (mq2Odometry != null) mq2Odometry.initialize(hardwareMap);
        mechanismHardware.initialize(hardwareMap);
        hardwareInitialized = true;
        super.initialize();
    }

    /** Requests mecanum drive values for the next robot update. */
    public void drive(double forward, double strafe, double rotate) {
        driveSubsystem.drive(forward, strafe, rotate);
    }

    /** Polls Pinpoint during INIT, while the drive subsystem is disabled. */
    public void updateMq2OdometryDuringInit() {
        if (mq2Odometry != null) mq2Odometry.update();
    }

    /** Applies the INIT menu choice at START, once Pinpoint is ready. */
    public void applyMq2StartPosition(Mq2StartPosition startPosition) {
        if (mq2Odometry != null && startPosition != null) {
            mq2Odometry.applyStartPose(startPosition.pose);
        }
    }

    public void toggleHiveAimLock() {
        if (mq2DriveController != null) mq2DriveController.toggleAimLock();
    }

    /** Selects an MQ2 target while aim lock is off. */
    public void selectMq2Hive(FirstStartHive hive) {
        if (mq2DriveController != null && hive != null) {
            mq2DriveController.selectHive(hive);
        }
    }

    public FirstStartHive getSelectedMq2Hive() {
        return mq2DriveController == null ? null : mq2DriveController.getSelectedHive();
    }

    public boolean isHiveAimLocked() {
        return mq2DriveController != null && mq2DriveController.isAimLocked();
    }

    public PoseEstimate getMq2Pose() {
        return driveSubsystem.getPoseEstimate();
    }

    public String getMq2OdometryStatus() {
        return mq2Odometry == null ? "Unavailable" : mq2Odometry.getStatus();
    }

    /** Requests drivetrain behavior that applies the stored drive values. */
    public void enableRequestedDrive() {
        driveSubsystem.enableRequestedDrive();
    }

    /**
     * Requests normal manual drivetrain behavior.
     *
     * <p>This TeleOp-facing name is retained for compatibility. Autonomous code should use
     * {@link #enableRequestedDrive()}.</p>
     */
    public void enableManualDrive() {
        enableRequestedDrive();
    }

    /** Requests the safe disabled drivetrain behavior. */
    public void disableDrive() {
        driveSubsystem.disableDrive();
    }

    /** Requests the current heading-hold placeholder behavior. */
    public void enableHeadingHold() {
        driveSubsystem.enableHeadingHold();
    }

    /** Requests normal forward intake behavior. */
    public void startIntake() {
        intakeSubsystem.startIntake();
    }

    /** Requests forward intake behavior at the supplied trigger power. */
    public void startIntake(double power) {
        intakeSubsystem.startIntake(power);
    }

    /** Requests the safe stopped intake behavior. */
    public void stopIntake() {
        intakeSubsystem.stopIntake();
    }

    /** Requests the baseline intake holding behavior. */
    public void holdIntake() {
        intakeSubsystem.hold();
    }

    /** Requests reverse intake eject behavior. */
    public void ejectIntake() {
        intakeSubsystem.eject();
    }

    /**
     * Toggles the sensor-driven intake loop.
     *
     * @return false only when a new start is blocked by a launching outtake or a full robot
     */
    public boolean toggleIntakeLoop() {
        if (intakeLoopSubsystem.isActive()) {
            intakeLoopSubsystem.requestStopAfterCurrentTask();
            return true;
        }
        if (outtakeSubsystem.isAnyLaunching() || intakeLoopSubsystem.isFull()) {
            return false;
        }
        intakeLoopSubsystem.requestStart();
        return true;
    }

    public boolean isIntakeLoopActive() {
        return intakeLoopSubsystem.isActive();
    }

    public String getIntakeLoopStateName() {
        return intakeLoopSubsystem.getStateName();
    }

    public int getGamePieceCount() {
        return intakeLoopSubsystem.getGamePieceCount();
    }

    public int getPollenCount() {
        return intakeLoopSubsystem.getPollenCount();
    }

    public int getNectarCount() {
        return intakeLoopSubsystem.getNectarCount();
    }

    /**
     * Resets stored game-piece counts only while the intake is stopped and neither outtake is
     * launching.
     *
     * @return true when the counts were reset
     */
    public boolean resetGamePieceCount() {
        if (intakeLoopSubsystem.isActive() || outtakeSubsystem.isAnyLaunching()) {
            return false;
        }
        intakeLoopSubsystem.resetGamePieceCounts();
        return true;
    }

    /** Runs the Pollen feed only while the Pollen outtake is fully in Launch. */
    public void setPollenLaunchFeedActive(boolean active) {
        boolean allowed = !intakeLoopSubsystem.isActive()
                && outtakeSubsystem.isPollenLaunching();
        intakeLoopSubsystem.requestManualMidtake(active && allowed);
    }

    /** Runs the midtake proportionally while the automatic intake loop is stopped. */
    public void setManualMidtakePower(double power) {
        intakeLoopSubsystem.requestManualMidtakePower(
                intakeLoopSubsystem.isActive() ? 0.0 : power);
    }

    /** Runs the Nectar launch feed only while the Nectar outtake is fully in Launch. */
    public void setNectarLaunchFeedActive(boolean active) {
        boolean allowed = !intakeLoopSubsystem.isActive()
                && outtakeSubsystem.isNectarLaunching();
        intakeLoopSubsystem.requestNectarLaunchFeed(active && allowed);
    }

    /** Runs the manually requested Nectar servo only while the intake loop is stopped. */
    public void setManualNectarServoActive(boolean active) {
        intakeLoopSubsystem.requestManualNectarServo(
                active && !intakeLoopSubsystem.isActive());
    }

    /** Moves the flower ramp to its 0.60 TeleOp starting position. */
    public void resetFlowerRampServo() {
        mechanismHardware.setFlowerRampPosition(
                TeamAMechanismHardware.FLOWER_RAMP_START_POSITION);
    }

    /** Moves the flower ramp to its second position at 0.75. */
    public void moveFlowerRampServoToSecondPosition() {
        mechanismHardware.setFlowerRampPosition(
                TeamAMechanismHardware.FLOWER_RAMP_SECOND_POSITION);
    }

    public String getIntakeSensorDetectionName() {
        return intakeLoopSubsystem.getIntakeDetectionName();
    }

    public String getPollenSensorDetectionName() {
        return intakeLoopSubsystem.getPollenDetectionName();
    }

    public double getIntakeSensorDistanceCm() {
        return intakeLoopSubsystem.getIntakeSensorDistanceCm();
    }

    public float getIntakeSensorHueDegrees() {
        return intakeLoopSubsystem.getIntakeSensorHueDegrees();
    }

    public float getIntakeSensorSaturation() {
        return intakeLoopSubsystem.getIntakeSensorSaturation();
    }

    public float getIntakeSensorValue() {
        return intakeLoopSubsystem.getIntakeSensorValue();
    }

    public double getPollenSensorDistanceCm() {
        return intakeLoopSubsystem.getPollenSensorDistanceCm();
    }

    public boolean isPollenPresent() {
        return intakeLoopSubsystem.isPollenPresent();
    }

    public boolean isMidtakeLocked() {
        return intakeLoopSubsystem.isMidtakeLocked();
    }

    public float getPollenSensorHueDegrees() {
        return intakeLoopSubsystem.getPollenSensorHueDegrees();
    }

    public float getPollenSensorSaturation() {
        return intakeLoopSubsystem.getPollenSensorSaturation();
    }

    public float getPollenSensorValue() {
        return intakeLoopSubsystem.getPollenSensorValue();
    }

    /** Requests the next pollen outtake mode. */
    public void cyclePollenOuttakeMode() {
        outtakeSubsystem.cyclePollenMode();
    }

    /** Requests the next nectar outtake mode. */
    public void cycleNectarOuttakeMode() {
        outtakeSubsystem.cycleNectarMode();
    }

    /** Requests vision searching when optional vision hardware is available. */
    public void enableVision() {
        visionSubsystem.enableVision();
    }

    /** Requests the safe disabled vision behavior. */
    public void disableVision() {
        visionSubsystem.disableVision();
    }

    /** Returns the active drivetrain state name for telemetry. */
    public String getDriveStateName() {
        return driveSubsystem.getCurrentStateName();
    }

    public double getRequestedForward() {
        return driveSubsystem.getRequestedForward();
    }

    public double getRequestedStrafe() {
        return driveSubsystem.getRequestedStrafe();
    }

    public double getRequestedRotate() {
        return driveSubsystem.getRequestedRotate();
    }

    public double getFrontLeftMotorPower() {
        return getDriveHardware().getFrontLeftPower();
    }

    public double getFrontRightMotorPower() {
        return getDriveHardware().getFrontRightPower();
    }

    public double getRearLeftMotorPower() {
        return getDriveHardware().getRearLeftPower();
    }

    public double getRearRightMotorPower() {
        return getDriveHardware().getRearRightPower();
    }

    /** Returns the active intake state name for telemetry. */
    public String getIntakeStateName() {
        return intakeSubsystem.getCurrentStateName();
    }

    /** Returns whether the optional intake hardware was found during initialization. */
    public boolean isIntakeAvailable() {
        return intakeSubsystem.isAvailable();
    }

    /** Returns the active pollen outtake state name for telemetry. */
    public String getPollenOuttakeStateName() {
        return outtakeSubsystem.getPollenStateName();
    }

    /** Returns the active nectar outtake state name for telemetry. */
    public String getNectarOuttakeStateName() {
        return outtakeSubsystem.getNectarStateName();
    }

    /** Returns the active vision state name for telemetry. */
    public String getVisionStateName() {
        return visionSubsystem.getCurrentStateName();
    }

    /** Returns whether optional vision hardware is available. */
    public boolean isVisionAvailable() {
        return visionSubsystem.isAvailable();
    }

    @Override
    protected void onStop() {
        robotHardware.stopAll();
        mechanismHardware.stop();
    }

    private DriveHardware getDriveHardware() {
        return robotHardware.getDriveHardware();
    }
}
