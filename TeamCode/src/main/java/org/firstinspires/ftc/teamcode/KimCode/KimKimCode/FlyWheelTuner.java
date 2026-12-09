package org.firstinspires.ftc.teamcode.KimCode.KimKimCode;

import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.Gamepad;
import com.qualcomm.robotcore.hardware.PIDFCoefficients;
import com.qualcomm.robotcore.util.ElapsedTime;

@TeleOp
public class FlyWheelTuner extends OpMode {
    private DcMotorEx outtake;
    private DcMotorEx intake;
    private DcMotorEx transfer;
    private final ElapsedTime timer = new ElapsedTime();
    public double highVelocity = 1500;
    public double lowVelocity = 1026.67;
    double curTargetVelocity = highVelocity;
    double F = 0;
    double P = 0;
    double[] stepSizes = {10.0, 1.0, 0.1, 0.01, 0.001, 0.0001};
    int stepIndex = 1;
    boolean lock = false;
    boolean shooting = false;

    @Override
    public void init() {

        outtake = hardwareMap.get(DcMotorEx.class, "outtake");
        intake = hardwareMap.get(DcMotorEx.class, "intake");
        transfer = hardwareMap.get(DcMotorEx.class, "transfer");
        outtake.setDirection(DcMotorSimple.Direction.FORWARD);
        intake.setDirection(DcMotorSimple.Direction.FORWARD);
        transfer.setDirection(DcMotorSimple.Direction.FORWARD);
        outtake.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
        outtake.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);


        PIDFCoefficients pidfCoefficients = new PIDFCoefficients(P, 0, 0, F);
        outtake.setPIDFCoefficients(DcMotor.RunMode.RUN_USING_ENCODER, pidfCoefficients);
    }

    @Override
    public void loop() {
        if (gamepad1.yWasPressed()) {
            if (curTargetVelocity == highVelocity) {
                curTargetVelocity = lowVelocity;
            } else {
                curTargetVelocity = highVelocity;
            }
        }

        if (gamepad1.bWasPressed()) {
            stepIndex = (stepIndex + 1) % stepSizes.length;
        }

        if (gamepad1.dpadRightWasPressed()) {
            F += stepSizes[stepIndex];
            }
        if (gamepad1.dpadLeftWasPressed()) {
            F -= stepSizes[stepIndex];
        }
        if (gamepad1.dpadUpWasPressed()) {
            P += stepSizes[stepIndex];
        }
        if (gamepad1.dpadDownWasPressed()) {
            P -= stepSizes[stepIndex];
        }


        if (gamepad1.left_trigger_pressed) {
            intake.setPower(1);
        } else {
            intake.setPower(0);
        }
        if (gamepad1.left_bumper) {
            transfer.setPower(-0.3);
        } else if (gamepad1.left_trigger_pressed){
            transfer.setPower(1);
        } else {
            transfer.setPower(0);
        }

        //shooting velocity
        shooting = gamepad1.right_trigger_pressed;
        if (gamepad1.rightBumperWasPressed()) {
            lock = !lock;
        }

        if (lock || shooting) {
            outtake.setVelocity(curTargetVelocity);
        } else {
            outtake.setVelocity(0);
        }






        // new PIDF coefficients

        PIDFCoefficients pidfCoefficients = new PIDFCoefficients(P, 0, 0, F);
        outtake.setPIDFCoefficients(DcMotor.RunMode.RUN_USING_ENCODER, pidfCoefficients);

        //set velocity


        double curVelocity = outtake.getVelocity();
        double error = curTargetVelocity - curVelocity;

        telemetry.addData("Target Velocity", curTargetVelocity);
        telemetry.addData("Current Velocity", "%.2f", curVelocity);
        telemetry.addData("Error", "%.2f", error);
        telemetry.addLine("--------------------");
        telemetry.addData("F Value", "%.4f", F);
        telemetry.addData("P Value", "%.4f", P);
        telemetry.addData("Current Step Size", "%.4f", stepSizes[stepIndex]);
        telemetry.addLine("--------------------");
        telemetry.addLine("Controls (Please Read):");
        telemetry.addData("Increase F", "Right D-Pad");
        telemetry.addData("Decrease F", "Left D-Pad");
        telemetry.addData("Increase P", "Up D-Pad");
        telemetry.addData("Decrease P", "Down D-Pad");
        telemetry.addData("Switch Step Size", "Circle Button");
        telemetry.addData("Switch Velocity (1500/1027)", "Triangle Button");
        telemetry.addData("Intake & Transfer", "Left Trigger");
        telemetry.addData("Reverse Transfer", "Left Bumper");
        telemetry.addData("FlyWheel Toggle", "Right Bumper");
        telemetry.addData("FlyWheel Hold", "Right Trigger");
    }
}