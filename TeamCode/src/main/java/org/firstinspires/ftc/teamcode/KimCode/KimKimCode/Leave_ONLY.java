package org.firstinspires.ftc.teamcode.KimCode.KimKimCode;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorSimple;

@Autonomous(name = "Forward Leave", group = "KimCode")
public final class Leave_ONLY extends LinearOpMode {
    @Override
    public void runOpMode() throws InterruptedException {
        DcMotor fr = hardwareMap.get(DcMotor.class, "fr");
        DcMotor fl = hardwareMap.get(DcMotor.class, "fl");
        DcMotor br = hardwareMap.get(DcMotor.class, "br");
        DcMotor bl = hardwareMap.get(DcMotor.class, "bl");

        fr.setDirection(DcMotorSimple.Direction.FORWARD);
        bl.setDirection(DcMotorSimple.Direction.REVERSE);
        fl.setDirection(DcMotorSimple.Direction.REVERSE);
        br.setDirection(DcMotorSimple.Direction.FORWARD);


        waitForStart();
        if (isStopRequested()) return;

        fr.setPower(1);
        fl.setPower(1);
        br.setPower(1);
        bl.setPower(1);
        sleep(250);
        fr.setPower(0);
        fl.setPower(0);
        br.setPower(0);
        bl.setPower(0);
    }
}
