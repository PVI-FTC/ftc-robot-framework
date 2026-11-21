package org.firstinspires.ftc.teamcode.KimCode.ClaudeKimCode;

import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.util.ElapsedTime;

/**
 * Controls the launcher wheel ("outtake") and the two motors that feed balls into it: the intake
 * and the transfer, which run together, as in the team's SimpleShoot and TeleopV1.
 *
 * <p>Call {@link #update()} once per loop. Firing happens in small timed steps, so it never makes
 * the loop wait. If any of the three motors is missing from the robot configuration, this class
 * does nothing instead of failing, so the robot can still finish its autonomous and park.</p>
 */
final class KimLauncher {
    private enum FireStep { IDLE, SPINNING_UP, FEEDING, GAP }

    /** The names the team's KimCode uses (SimpleShoot, SimplerShoot, TeleopV1). */
    private static final String LAUNCHER_MOTOR_NAME = "outtake";
    private static final String INTAKE_MOTOR_NAME = "intake";
    private static final String TRANSFER_MOTOR_NAME = "transfer";
    /**
     * The team's KimCode leaves these three motors at their default direction and runs them with
     * positive power to shoot, so FORWARD matches it. Check on the robot.
     */
    private static final DcMotorSimple.Direction LAUNCHER_DIRECTION =
            DcMotorSimple.Direction.FORWARD;
    private static final DcMotorSimple.Direction FEED_DIRECTION = DcMotorSimple.Direction.FORWARD;

    /** PLACEHOLDER values below; tune them with HiveLauncherTest. */
    private static final double FEED_POWER = 0.8;
    /** PLACEHOLDER: intake power when collecting balls or pushing them back out. */
    private static final double INTAKE_POWER = 0.8;
    private static final double FEED_SECONDS = 0.35;
    private static final double GAP_SECONDS = 0.60;
    private static final double SPEED_TOLERANCE_TICKS_PER_SECOND = 40.0;
    /** A shot still goes after this long, so a slow wheel can't use up all of AUTO. */
    private static final double SPIN_UP_TIME_LIMIT_SECONDS = 2.0;

    private final DcMotorEx launcherMotor;
    /** The intake also pushes balls toward the launcher, so it is half of the feed. */
    private final DcMotorEx intakeMotor;
    private final DcMotorEx transferMotor;
    private final ElapsedTime stepTimer = new ElapsedTime();
    private FireStep step = FireStep.IDLE;
    private double targetSpeed;
    private int shotsLeft;

    KimLauncher(HardwareMap hardwareMap) {
        launcherMotor = hardwareMap.tryGet(DcMotorEx.class, LAUNCHER_MOTOR_NAME);
        intakeMotor = hardwareMap.tryGet(DcMotorEx.class, INTAKE_MOTOR_NAME);
        transferMotor = hardwareMap.tryGet(DcMotorEx.class, TRANSFER_MOTOR_NAME);
        if (isAvailable()) {
            launcherMotor.setDirection(LAUNCHER_DIRECTION);
            launcherMotor.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
            launcherMotor.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);
            intakeMotor.setDirection(FEED_DIRECTION);
            transferMotor.setDirection(FEED_DIRECTION);
        }
    }

    boolean isAvailable() {
        return launcherMotor != null && intakeMotor != null && transferMotor != null;
    }

    /** Starts the wheel or changes its speed. It keeps running until {@link #stop()}. */
    void spinUpTo(double ticksPerSecond) {
        targetSpeed = ticksPerSecond;
        if (isAvailable()) {
            launcherMotor.setVelocity(ticksPerSecond);
        }
    }

    /** Starts firing, with the wheel already set by {@link #spinUpTo(double)}. */
    void fire(int shots) {
        if (isAvailable() && shots > 0) {
            shotsLeft = shots;
            enter(FireStep.SPINNING_UP);
        }
    }

    /** Moves firing along by one small step. Call once per loop. */
    void update() {
        switch (step) {
            case SPINNING_UP:
                if (isAtSpeed() || stepTimer.seconds() >= SPIN_UP_TIME_LIMIT_SECONDS) {
                    startFeeding();
                }
                break;
            case FEEDING:
                if (stepTimer.seconds() >= FEED_SECONDS) {
                    finishShot();
                }
                break;
            case GAP:
                // The wheel slows down after a shot, so give it time to recover.
                if (stepTimer.seconds() >= GAP_SECONDS && (isAtSpeed()
                        || stepTimer.seconds() >= GAP_SECONDS + SPIN_UP_TIME_LIMIT_SECONDS)) {
                    startFeeding();
                }
                break;
            case IDLE:
            default:
                break;
        }
    }

    /** True when no shots are left. Also true if the launcher is missing. */
    boolean isDoneFiring() {
        return step == FireStep.IDLE;
    }

    boolean isAtSpeed() {
        return isAvailable() && Math.abs(actualSpeed() - targetSpeed)
                <= SPEED_TOLERANCE_TICKS_PER_SECOND;
    }

    double targetSpeed() {
        return targetSpeed;
    }

    double actualSpeed() {
        return isAvailable() ? launcherMotor.getVelocity() : 0.0;
    }

    int shotsLeft() {
        return shotsLeft;
    }

    String stepName() {
        return step.name();
    }

    /**
     * Runs the intake inward to collect balls. The intake is also part of the feed, so this is
     * ignored while firing. Call {@link #intakeStop()} to stop it.
     */
    void intakeIn() {
        runIntake(INTAKE_POWER);
    }

    /** Runs the intake outward to push balls back out. Ignored while firing. */
    void intakeOut() {
        runIntake(-INTAKE_POWER);
    }

    /** Stops the intake. Ignored while firing. */
    void intakeStop() {
        runIntake(0.0);
    }

    private void runIntake(double power) {
        if (isAvailable() && step == FireStep.IDLE) {
            intakeMotor.setPower(power);
        }
    }

    /** Stops both motors and forgets any shots that were left. */
    void stop() {
        shotsLeft = 0;
        targetSpeed = 0.0;
        step = FireStep.IDLE;
        if (isAvailable()) {
            setFeedPower(0.0);
            launcherMotor.setPower(0.0);
        }
    }

    private void startFeeding() {
        setFeedPower(FEED_POWER);
        enter(FireStep.FEEDING);
    }

    private void finishShot() {
        setFeedPower(0.0);
        shotsLeft--;
        enter(shotsLeft > 0 ? FireStep.GAP : FireStep.IDLE);
    }

    /** The intake and the transfer always feed together. */
    private void setFeedPower(double power) {
        intakeMotor.setPower(power);
        transferMotor.setPower(power);
    }

    private void enter(FireStep newStep) {
        step = newStep;
        stepTimer.reset();
    }
}
