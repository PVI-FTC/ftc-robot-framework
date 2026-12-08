package org.firstinspires.ftc.teamcode;

import com.acmerobotics.dashboard.FtcDashboard;
import com.acmerobotics.dashboard.config.Config;
import com.acmerobotics.dashboard.telemetry.MultipleTelemetry;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.util.ElapsedTime;

@Config // Exposes public static variables to FTC Dashboard
@TeleOp(name = "Flywheel PIDF Tuner")
public class FlyWheelTuner extends LinearOpMode {

    // Live-editable variables in FTC Dashboard
    public static double TARGET_VELOCITY = 1026.67 ; // ticks per second
    public static double P = 0;
    public static double I = 0;
    public static double D = 0;
    public static double F = 11.7;

    private static final double VELOCITY_RUN_SECONDS = 10.0;
    private static final double VALUE_STEP = 0.1;
    private static final double TRIGGER_THRESHOLD = 0.5;

    private final ElapsedTime velocityTimer = new ElapsedTime();
    private int selectedValue = 0;
    private boolean editing;
    private boolean previousA;
    private boolean previousDpadUp;
    private boolean previousDpadDown;
    private boolean previousDpadLeft;
    private boolean previousDpadRight;
    private boolean previousRightTrigger;
    private boolean velocityRunActive;

    @Override
    public void runOpMode() {
        DcMotorEx outtake = hardwareMap.get(DcMotorEx.class, "outtake");
        outtake.setMode(DcMotor.RunMode.RUN_USING_ENCODER);

        // Sends telemetry to both Driver Station and FTC Dashboard
        telemetry = new MultipleTelemetry(telemetry, FtcDashboard.getInstance().getTelemetry());

        waitForStart();

        while (opModeIsActive()) {
            updateTunerControls();

            // Dashboard and gamepad changes both update these same PIDF fields.
            outtake.setVelocityPIDFCoefficients(P, I, D, F);

            boolean rightTriggerPressed = gamepad1.right_trigger > TRIGGER_THRESHOLD;
            if (rightTriggerPressed && !previousRightTrigger) {
                velocityRunActive = true;
                velocityTimer.reset();
            }

            if (velocityRunActive && velocityTimer.seconds() >= VELOCITY_RUN_SECONDS) {
                velocityRunActive = false;
            }

            outtake.setVelocity(velocityRunActive ? TARGET_VELOCITY : 0.0);

            // Graph these two lines in the Dashboard
            telemetry.addData("Target Velocity", TARGET_VELOCITY);
            telemetry.addData("Current Velocity", outtake.getVelocity());
            telemetry.addData("Flywheel", velocityRunActive ? "Running" : "Stopped");
            telemetry.addData("PIDF Controls", "D-pad Left/Right select, A edit, Up/Down change");
            addPidfTelemetry();
            telemetry.update();

            previousRightTrigger = rightTriggerPressed;
        }
    }

    private void updateTunerControls() {
        boolean aPressed = gamepad1.a && !previousA;
        boolean upPressed = gamepad1.dpad_up && !previousDpadUp;
        boolean downPressed = gamepad1.dpad_down && !previousDpadDown;
        boolean leftPressed = gamepad1.dpad_left && !previousDpadLeft;
        boolean rightPressed = gamepad1.dpad_right && !previousDpadRight;

        if (aPressed) {
            editing = !editing;
        }

        if (!editing) {
            if (leftPressed) {
                selectedValue = (selectedValue + 3) % 4;
            }
            if (rightPressed) {
                selectedValue = (selectedValue + 1) % 4;
            }
        } else {
            if (upPressed) {
                changeSelectedValue(VALUE_STEP);
            }
            if (downPressed) {
                changeSelectedValue(-VALUE_STEP);
            }
        }

        previousA = gamepad1.a;
        previousDpadUp = gamepad1.dpad_up;
        previousDpadDown = gamepad1.dpad_down;
        previousDpadLeft = gamepad1.dpad_left;
        previousDpadRight = gamepad1.dpad_right;
    }

    private void changeSelectedValue(double amount) {
        switch (selectedValue) {
            case 0:
                P = roundToTenth(P + amount);
                break;
            case 1:
                I = roundToTenth(I + amount);
                break;
            case 2:
                D = roundToTenth(D + amount);
                break;
            case 3:
                F = roundToTenth(F + amount);
                break;
            default:
                break;
        }
    }

    private double roundToTenth(double value) {
        return Math.round(value * 10.0) / 10.0;
    }

    private void addPidfTelemetry() {
        telemetry.addData(selectedValue == 0 ? "-> P" : "   P", P);
        telemetry.addData(selectedValue == 1 ? "-> I" : "   I", I);
        telemetry.addData(selectedValue == 2 ? "-> D" : "   D", D);
        telemetry.addData(selectedValue == 3 ? "-> F" : "   F", F);
        telemetry.addData("Edit Mode", editing ? "ON - Up/Down changes value" : "OFF - Left/Right selects");
    }
}
