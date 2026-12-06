package org.firstinspires.ftc.teamcode.opmodes.teleop;

import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.PIDFCoefficients;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.teamcode.core.input.InputManager;
import org.firstinspires.ftc.teamcode.robots.teamA.TeamAPollenTuningRobot;

@TeleOp(name = "Team A Pollen PIDF Tuner", group = "Team A Testing")
public final class TeamAPollenPidfTuner extends OpMode {
    private static final String[] GAIN_NAMES = {"P", "I", "D", "F"};
    private static final double SPEED_TOLERANCE = 45.0;
    private static final double SETTLE_SECONDS = 0.15;

    private final TeamAPollenTuningRobot robot = new TeamAPollenTuningRobot();
    private final ElapsedTime clock = new ElapsedTime();
    private InputManager input;
    private TeamADpadInputManager dpad;
    private PIDFCoefficients baseline;
    private double[] original;
    private double[] gains;
    private int selected;
    private boolean bumperReleased;
    private boolean feeding;
    private double inBandSince = Double.NaN;
    private double trialStart = Double.NaN;
    private double minimumSpeed;
    private boolean hasTrial;
    private double recoveryTime = Double.NaN;
    private boolean speedDropped;

    @Override
    public void init() {
        input = new InputManager(gamepad1);
        dpad = new TeamADpadInputManager(gamepad1);
        robot.initialize(hardwareMap);
        baseline = robot.getBaseline();
        original = new double[]{baseline.p, baseline.i, baseline.d, baseline.f};
        gains = original.clone();
        telemetry.addLine("Stationary test. Release right bumper before the first spin.");
        telemetry.update();
    }

    @Override
    public void loop() {
        input.update();
        dpad.update();
        updateGains();

        if (!input.isRightBumperHeld()) {
            bumperReleased = true;
        }
        boolean spin = bumperReleased && input.isRightBumperHeld();
        double target = robot.getLaunchTarget();
        double velocity = robot.getVelocity();
        double now = clock.seconds();
        boolean inBand = spin && Math.abs(target - velocity) <= SPEED_TOLERANCE;
        if (!inBand) {
            inBandSince = Double.NaN;
        } else if (Double.isNaN(inBandSince)) {
            inBandSince = now;
        }
        boolean ready = inBand && now - inBandSince >= SETTLE_SECONDS;
        boolean wasFeeding = feeding;
        if (!spin || !input.isBHeld()) {
            feeding = false;
        } else if (input.wasBJustPressed() && ready) {
            feeding = true;
        }
        robot.update(spin, feeding);
        updateTrial(spin, feeding && !wasFeeding, velocity, ready, inBand, now);
        showMenu(spin, ready, target, velocity);
    }

    private void updateGains() {
        if (dpad.wasUpJustPressed()) {
            selected = (selected + GAIN_NAMES.length - 1) % GAIN_NAMES.length;
        } else if (dpad.wasDownJustPressed()) {
            selected = (selected + 1) % GAIN_NAMES.length;
        }

        if (input.wasXJustPressed()) {
            robot.applyGains(baseline);
            gains = original.clone();
            inBandSince = Double.NaN;
            return;
        }
        int direction = 0;
        if (dpad.wasRightJustPressed()) {
            direction = 1;
        } else if (dpad.wasLeftJustPressed()) {
            direction = -1;
        }
        if (direction != 0) {
            double[] next = gains.clone();
            double ceiling = original[selected] + 20.0 * stepSize();
            next[selected] = Math.max(0.0,
                    Math.min(ceiling, gains[selected] + direction * stepSize()));
            if (next[selected] != gains[selected]) {
                robot.applyGains(new PIDFCoefficients(next[0], next[1], next[2], next[3],
                        baseline.algorithm));
                gains = next;
                inBandSince = Double.NaN;
            }
        }
    }

    private double stepSize() {
        return Math.max(0.01, Math.abs(original[selected]) * 0.05);
    }

    private void updateTrial(boolean spin, boolean startedFeed, double velocity,
                             boolean ready, boolean inBand, double now) {
        if (startedFeed) {
            hasTrial = true;
            trialStart = now;
            minimumSpeed = velocity;
            speedDropped = false;
            recoveryTime = Double.NaN;
        }
        if (!spin) {
            trialStart = Double.NaN;
        } else if (!Double.isNaN(trialStart) && Double.isNaN(recoveryTime)) {
            minimumSpeed = Math.min(minimumSpeed, velocity);
            speedDropped |= !inBand;
            if (speedDropped && ready && !feeding) {
                recoveryTime = inBandSince - trialStart;
            } else if (now - trialStart > 3.0) {
                trialStart = Double.NaN;
            }
        }
    }

    private void showMenu(boolean spin, boolean ready, double target, double velocity) {
        telemetry.addLine("Hold RB to spin | Tap B when READY to feed (hold to continue)");
        telemetry.addLine("D-pad up/down selects | left/right adjusts | X restores");
        telemetry.addData("Launcher", !spin ? "OFF" : ready ? "READY" : "SPINNING");
        telemetry.addData("Actual / commanded (ticks/s)", "%.0f / %.0f",
                velocity, spin ? target : 0.0);
        telemetry.addData("Launch setpoint (ticks/s)", "%.0f", target);
        for (int i = 0; i < gains.length; i++) {
            telemetry.addData((selected == i ? "> " : "") + GAIN_NAMES[i],
                    "%.3f (original %.3f)", gains[i], original[i]);
        }
        telemetry.addData("Adjustment step", "%.3f", stepSize());
        if (hasTrial) {
            telemetry.addData("Lowest trial speed (ticks/s)", "%.0f", minimumSpeed);
        }
        if (!Double.isNaN(recoveryTime)) {
            telemetry.addData("Feed press to recovery (s)", "%.2f", recoveryTime);
        } else if (hasTrial) {
            telemetry.addData("Recovery", !Double.isNaN(trialStart) ? "Measuring"
                    : speedDropped ? "No recovery recorded" : "No speed deviation detected");
        }
        telemetry.update();
    }

    @Override
    public void stop() {
        robot.stop();
    }
}
