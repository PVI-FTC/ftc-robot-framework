package org.firstinspires.ftc.teamcode.KimCode.KimKimCode.Disabled;

import com.acmerobotics.dashboard.FtcDashboard;
import com.acmerobotics.dashboard.telemetry.MultipleTelemetry;
import com.qualcomm.robotcore.eventloop.opmode.Disabled;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;

@Disabled // Exposes public static variables to FTC Dashboard
@TeleOp(name = "Flywheel PIDF Tuner OLD")
public class pidftuner extends LinearOpMode {

    // Live-editable variables in FTC Dashboard
    public static double TARGET_VELOCITY = 1026.67 ; // ticks per second
    public static double P = 0;
    public static double I = 0;
    public static double D = 0;
    public static double F = 11.7;

    @Override
    public void runOpMode() {
        DcMotorEx outtake = hardwareMap.get(DcMotorEx.class, "outtake");
        outtake.setMode(DcMotor.RunMode.RUN_USING_ENCODER);

        // Sends telemetry to both Driver Station and FTC Dashboard
        telemetry = new MultipleTelemetry(telemetry, FtcDashboard.getInstance().getTelemetry());

        waitForStart();

        while (opModeIsActive()) {
            // Continuously apply whatever PIDF values are currently in the Dashboard
            outtake.setVelocityPIDFCoefficients(P, I, D, F);
            outtake.setVelocity(TARGET_VELOCITY);

            // Graph these two lines in the Dashboard
            telemetry.addData("Target Velocity", TARGET_VELOCITY);
            telemetry.addData("Current Velocity", outtake.getVelocity());
            telemetry.update();
        }
    }
}