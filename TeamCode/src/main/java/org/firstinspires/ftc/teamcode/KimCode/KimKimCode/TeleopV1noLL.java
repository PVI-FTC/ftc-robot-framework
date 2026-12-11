package org.firstinspires.ftc.teamcode.KimCode.KimKimCode;

import com.pedropathing.follower.Follower;
import org.firstinspires.ftc.teamcode.pedro.Constants;

import com.pedropathing.follower.ManualDrive;
import com.pedropathing.math.Pose;
import com.pedropathing.drivetrain.DrivePowers;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.PIDFCoefficients;
import com.qualcomm.robotcore.util.ElapsedTime;

@TeleOp(name = "Experimental Teleop", group = "KimCode")
public class TeleopV1noLL extends OpMode {
    private DcMotorEx outtake;
    private DcMotorEx intake;
    private DcMotorEx transfer;
    private boolean shooting = false;
    private boolean rightHive  = true;
    private Follower follower;
    private double rightHiveX = 62;
    private double rightHiveY = 62;
    private double leftHiveX = 62;
    private double leftHiveY = 84;

    @Override
    public void init() {
        follower = Constants.create(hardwareMap);

        outtake = hardwareMap.get(DcMotorEx.class, "outtake");
        intake = hardwareMap.get(DcMotorEx.class, "intake");
        transfer = hardwareMap.get(DcMotorEx.class, "transfer");
        outtake.setDirection(DcMotorSimple.Direction.FORWARD);
        intake.setDirection(DcMotorSimple.Direction.FORWARD);
        transfer.setDirection(DcMotorSimple.Direction.FORWARD);
        outtake.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
        outtake.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        PIDFCoefficients pidfCoefficients = new PIDFCoefficients(100, 0, 0, 18);
        outtake.setPIDFCoefficients(DcMotor.RunMode.RUN_USING_ENCODER, pidfCoefficients);

        telemetry.addData("Status", "Initialized");
        telemetry.update();
    }
    @Override
    public void start() {
        if (OpModeStorage.autonomousEndPose != null) {
            follower.setPose(OpModeStorage.autonomousEndPose);
        } else {
            follower.setPose(new Pose(0, 0, 0)); // Fallback if TeleOp runs standalone
        }
        follower.update();

        telemetry.addData("Status", "Running");
        telemetry.update();
    }

    @Override
    public void loop() {
        //commands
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
        if (gamepad1.right_trigger_pressed) {
            outtake.setVelocity(1026.67);
        } else {
            outtake.setVelocity(0);
        }
        if (gamepad1.rightBumperWasPressed()) {
            shooting = !shooting;
        }
        //switch values
        if (gamepad2.dpad_left) {
            rightHive = false;
        }
        if (gamepad2.dpad_right) {
            rightHive = true;
        }

        //driving
        if (!shooting) {
            ManualDrive.driveOrHold(
                follower,
                -gamepad1.left_stick_y,
                gamepad1.left_stick_x,
                gamepad1.right_stick_x
        ); } else if (rightHive){
            double targetHeading = Math.atan2(
                    rightHiveY - follower.pose().y(),
                    rightHiveX - follower.pose().x()
            );
            DrivePowers powers = ManualDrive.headingLock(
                     follower,
                     Constants.foresightConfig.headingFeedback.get(),
                    new DrivePowers(
                            -gamepad1.left_stick_y,
                            -gamepad1.left_stick_x,
                            -gamepad1.right_stick_x
                    ),
                     targetHeading,
                     Constants.foresightConfig.headingBrakeCoefficients.get().x(),
                     Constants.foresightConfig.headingBrakeCoefficients.get().y(),
                     0.5
            );
            follower.manual(powers);


        } else {
            double targetHeading = Math.atan2(
                    leftHiveY - follower.pose().y(),
                    leftHiveX - follower.pose().x()
            );
            DrivePowers powers = ManualDrive.headingLock(
                    follower,
                    Constants.foresightConfig.headingFeedback.get(),
                    new DrivePowers(
                            -gamepad1.left_stick_y,
                            -gamepad1.left_stick_x,
                            -gamepad1.right_stick_x
                    ),
                    targetHeading,
                    Constants.foresightConfig.headingBrakeCoefficients.get().x(),
                    Constants.foresightConfig.headingBrakeCoefficients.get().y(),
                    0.5
            );
            follower.manual(powers);
        }
        follower.update();
        //relocalize
        if (gamepad2.aWasPressed()) {
            Pose cornerPose = new Pose(9.3, 9.3, Math.toRadians(90));
            follower.setPose(cornerPose);
        }
        //telemtery
        telemetry.addData("Robot X", follower.pose().x());
        telemetry.addData("Robot Y", follower.pose().y());
        telemetry.addData("Shooting Mode", shooting);
        telemetry.addData("Selected Hive", rightHive ? "Right" : "Left");
    }
}