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
import com.qualcomm.robotcore.util.ElapsedTime;

@TeleOp
public class TeleopV1noLL extends OpMode {
    private DcMotorEx outtake;
    private DcMotorEx intake;
    private DcMotorEx transfer;
    private final ElapsedTime timer = new ElapsedTime();
    private final ElapsedTime shotclock = new ElapsedTime();
    private boolean shooting = false;
    private boolean rightHive  = true;
    private Follower follower;
    private double rightHiveX = 1.0;
    private double rightHiveY = 1.0;
    private double leftHiveX = 1.0;
    private double leftHiveY = 1.0;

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

        telemetry.addData("Status", "Initialized");
        telemetry.update();
    }
    @Override
    public void start() {
        follower.setPose(OpModeStorage.autonomousEndPose);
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
            intake.setVelocity(0);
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
        if (gamepad1.a) {
            Pose cornerPose = new Pose(10.5, 10.5, Math.toRadians(90));
            // On the fly Pose creation, we dont recommend this for Autonomous. Only accepts radians for heading
            follower.setPose(cornerPose); // overrides our pose
        }
        //telemtery
        telemetry.addData("Robot X", follower.pose().x());
        telemetry.addData("Robot X", follower.pose().y());
    }
}