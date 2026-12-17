package org.firstinspires.ftc.teamcode.KimCode.KimKimCode;

import com.acmerobotics.dashboard.FtcDashboard;
import com.acmerobotics.dashboard.config.Config;
import com.acmerobotics.dashboard.telemetry.MultipleTelemetry;
import com.qualcomm.hardware.lynx.LynxModule;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.VoltageSensor;
import com.qualcomm.robotcore.util.ElapsedTime;
import com.qualcomm.robotcore.util.Range;

import java.util.List;

@Config
@TeleOp(name = "Basic Teleop", group = "KimCode")
public class TeleopV1noLLOLD extends LinearOpMode {
    private DcMotor fr;
    private DcMotor fl;
    private DcMotor br;
    private DcMotor bl;
    private DcMotorEx outtake;
    private DcMotorEx intake;
    private DcMotorEx transfer;
    private VoltageSensor batteryVoltageSensor;
    private List<LynxModule> allHubs;
    private final ElapsedTime timer = new ElapsedTime();
    private final ElapsedTime readyTimer = new ElapsedTime();
    private boolean intaking = false;
    private boolean shooting = false;

    //--------PIDF STUFF----------------
    public static double kP = 0.0015;
    public static double kI = 0.0;
    public static double kD = 0.0;
    public static double kF = 17.0 / 32767.0;
    public static double shootingVelocity = 1026.7;
    public static double bangBang = 850.0;
    public static double readyTolerance = 20.0;
    public static double readyTime = 0.2;
    private double integralSum = 0;
    private double lastError = 0;
    private boolean flywheelReady = false;
    private boolean readyTiming = false;
    private boolean previousReady = false;
    //----------------------------------

    @Override
    public void runOpMode() {
        // Enable manual bulk caching on all connected hubs
        allHubs = hardwareMap.getAll(LynxModule.class);
        for (LynxModule hub : allHubs) {
            hub.setBulkCachingMode(LynxModule.BulkCachingMode.MANUAL);
        }

        fr = hardwareMap.get(DcMotor.class, "fr");
        fl = hardwareMap.get(DcMotor.class, "fl");
        br = hardwareMap.get(DcMotor.class, "br");
        bl = hardwareMap.get(DcMotor.class, "bl");

        fr.setDirection(DcMotorSimple.Direction.FORWARD);
        bl.setDirection(DcMotorSimple.Direction.REVERSE);
        fl.setDirection(DcMotorSimple.Direction.REVERSE);
        br.setDirection(DcMotorSimple.Direction.FORWARD);

        outtake = hardwareMap.get(DcMotorEx.class, "outtake");
        intake = hardwareMap.get(DcMotorEx.class, "intake");
        transfer = hardwareMap.get(DcMotorEx.class, "transfer");
        outtake.setDirection(DcMotorSimple.Direction.FORWARD);
        intake.setDirection(DcMotorSimple.Direction.FORWARD);
        transfer.setDirection(DcMotorSimple.Direction.FORWARD);
        outtake.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        outtake.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);

        batteryVoltageSensor = hardwareMap.voltageSensor.iterator().next();

        telemetry = new MultipleTelemetry(telemetry, FtcDashboard.getInstance().getTelemetry());

        telemetry.addData("Status", "Initialized");
        telemetry.update();

        waitForStart();

        timer.reset();

        telemetry.addData("Status", "Running");
        telemetry.update();

        while (opModeIsActive()) {
            // Clear bulk cache once at the start of every loop
            for (LynxModule hub : allHubs) {
                hub.clearBulkCache();
            }

            //--------COMMANDS----------------

            if (gamepad1.leftTriggerWasPressed()) {
                intaking = !intaking;
            }

            if (gamepad1.right_bumper) {
                intake.setPower(-1);
            } else if (intaking) {
                intake.setPower(1);
            } else {
                intake.setPower(0);
            }

            if (gamepad1.left_bumper) {
                transfer.setPower(-0.3);
            } else if (intaking) {
                transfer.setPower(1);
            } else {
                transfer.setPower(0);
            }

            if (gamepad1.rightTriggerWasPressed()) {

                shooting = !shooting;

                // Reset controller variables
                integralSum = 0;
                lastError = 0;

                // Reset ready detection
                flywheelReady = false;
                readyTiming = false;
                previousReady = false;
            }

            //--------FLYWHEEL PID----------------

            double currentVelocity = outtake.getVelocity();

            double dt = timer.seconds();
            timer.reset();

            if (dt <= 0) {
                dt = 0.001;
            }

            double error = shootingVelocity - currentVelocity;
            double power = 0.0;

            if (shooting) {
                if (currentVelocity < bangBang) {
                    power = 1.0;
                    integralSum = 0;
                    lastError = error;
                } else {
                    integralSum += error * dt;
                    integralSum = Range.clip(integralSum, -5000, 5000);

                    double derivative = (error - lastError) / dt;
                    double ff = kF * shootingVelocity;
                    double p = kP * error;
                    double i = kI * integralSum;
                    double d = kD * derivative;

                    double rawPower = ff + p + i + d;

                    // Battery voltage compensation
                    double voltage = batteryVoltageSensor.getVoltage();

                    if (voltage > 0 && !Double.isNaN(voltage) && !Double.isInfinite(voltage)) {
                        power = rawPower * (12.0 / voltage);
                    } else {
                        power = rawPower;
                    }
                    lastError = error;
                }

            } else {
                power = 0.0;
                integralSum = 0;
                lastError = 0;
            }

            power = Range.clip(power, 0.0, 1.0);

            outtake.setPower(power);

            //--------RUMBLE----------------

            if (shooting && Math.abs(error) <= readyTolerance) {
                if (!readyTiming) {
                    readyTimer.reset();
                    readyTiming = true;
                }
                if (readyTimer.seconds() >= readyTime) {
                    flywheelReady = true;
                }
            } else {
                flywheelReady = false;
                readyTiming = false;
            }

            if (flywheelReady && !previousReady) {
                gamepad1.rumble(1.0, 1.0, 250);
            }

            previousReady = flywheelReady;

            //--------DRIVING----------------
            double y = -gamepad1.left_stick_y;
            double x = gamepad1.left_stick_x;
            double turnInput = gamepad1.right_stick_x;
            double rx = Math.copySign(Math.pow(Math.abs(turnInput), 0.65), turnInput);
            double denominator = Math.max(Math.abs(y) + Math.abs(x) + Math.abs(rx), 1);
            double frontLeftPower = (y + x + rx) / denominator;
            double backLeftPower = (y - x + rx) / denominator;
            double frontRightPower = (y - x - rx) / denominator;
            double backRightPower = (y + x - rx) / denominator;

            fl.setPower(frontLeftPower);
            bl.setPower(backLeftPower);
            fr.setPower(frontRightPower);
            br.setPower(backRightPower);

            //--------TELEMETRY----------------

            telemetry.addData("Loop Hz", 1.0 / dt);
            telemetry.addData("Shooting", shooting);
            telemetry.addData("Flywheel Ready", flywheelReady);
            telemetry.addData("Target Velocity", shootingVelocity);
            telemetry.addData("Current Velocity", currentVelocity);
            telemetry.addData("Velocity Error", error);
            telemetry.addData("Flywheel Power", power);
            telemetry.addData("Ready Timer", readyTiming ? readyTimer.seconds() : 0.0);
            telemetry.addData("Intaking", intaking);
            telemetry.update();
        }
    }
}