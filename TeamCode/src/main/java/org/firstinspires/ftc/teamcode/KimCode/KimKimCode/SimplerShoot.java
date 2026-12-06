package org.firstinspires.ftc.teamcode.KimCode.KimKimCode;

import com.pedropathing.api.Paths;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.pedropathing.follower.Follower;
import org.firstinspires.ftc.teamcode.pedro.Constants;
import com.pedropathing.api.PoseFactory;
import com.pedropathing.math.Pose;
import static com.pedropathing.api.Paths.*;
import com.pedropathing.paths.Path;
import com.pedropathing.ivy.Scheduler;
import static com.pedropathing.ivy.Scheduler.schedule;
import static com.pedropathing.ivy.pedro.PedroCommands.follow;
import com.pedropathing.ivy.Command;
import com.pedropathing.ivy.Scheduler;
import com.qualcomm.robotcore.hardware.Blinker;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.util.ElapsedTime;
import static com.pedropathing.ivy.Scheduler.schedule;
import static com.pedropathing.ivy.groups.Groups.sequential;
import static java.lang.Thread.sleep;

@Autonomous
public class SimplerShoot extends OpMode {
    private Follower follower;
    private final PoseFactory p = PoseFactory.degrees();
    private DcMotor fr;
    private DcMotor fl;
    private DcMotor br;
    private DcMotor bl;
    private DcMotorEx outtake;
    private DcMotorEx intake;
    private DcMotorEx transfer;
    private final ElapsedTime timer = new ElapsedTime();

    //Poses---------------------------------
    private final Pose Start = p.of(56, 9.14, 90);
    private final Pose OneStart = Start;
    private final Pose OneControl = p.of(46.89, 40.91, 0);
    private final Pose OneEnd = p.of(20.4, 14.49, 40);
    private final Pose TwoStart = OneEnd;
    private final Pose TwoEnd = p.of(16.06, 90.77, 0);

    //--------------------------------------

    //Paths---------------------------------
    public Path Path1(){
        return Paths.curve(OneStart,OneControl,OneEnd).linear(Start, OneEnd);
    }
    public Path Path2() {
        return Paths.line(TwoStart, TwoEnd).linear(TwoStart, TwoEnd);
    }
    //----------------------------------------

    //COMMANDS-------------------------------------
    Command Shoot = Command.build()
            .setStart(() -> {
                timer.reset();
                outtake.setVelocity(rpmToTicksPerSec(2200));
            })
            .setExecute(() -> {
                if (timer.seconds() >= 5.0) {
                    intake.setPower(1);
                    transfer.setPower(1);
                    sleep(1000);
                    intake.setPower(0);
                    transfer.setPower(0);
                }
            })
            .setDone(() -> timer.seconds() >= 12.0
            )
            .setEnd(endCondition -> {
                intake.setPower(0);
                transfer.setPower(0);
                outtake.setPower(0);
            });
    //--------------------------------------------


    //FINAL ROUTINE --------------------
    private Command autoRoutine() {
        return sequential(
                follow(follower, Path1()),
                Shoot,
                follow(follower, Path2())
        );
    }
    //--------------------------------

    @Override
    public void init() {
        follower = Constants.create(hardwareMap);
        follower.setPose(Start);
        Scheduler.reset();
        follower.update();

        //hardware mapping-------------------------------------------------------
        fr = hardwareMap.get(DcMotor.class, "fr");
        fl = hardwareMap.get(DcMotor.class, "fl");
        br = hardwareMap.get(DcMotor.class, "br");
        bl = hardwareMap.get(DcMotor.class, "bl");

        fr.setDirection(DcMotorSimple.Direction.FORWARD);
        bl.setDirection(DcMotorSimple.Direction.REVERSE);
        fl.setDirection(DcMotorSimple.Direction.REVERSE);
        br.setDirection(DcMotorSimple.Direction.FORWARD);

        //outtake.setDirection(DcMotorSimple.Direction.FORWARD);
        //intake.setDirection(DcMotorSimple.Direction.REVERSE);
        //transfer.setDirection(DcMotorSimple.Direction.REVERSE);

        outtake = hardwareMap.get(DcMotorEx.class, "outtake");
        intake = hardwareMap.get(DcMotorEx.class, "intake");
        transfer = hardwareMap.get(DcMotorEx.class, "transfer");
        //----------------------------------------------------------------------
    }
    @Override
    public void start() {
        schedule(autoRoutine());
    }
    @Override
    public void loop() {
        follower.update();
        Scheduler.execute();

        telemetry.addData("X", follower.pose().x());
        telemetry.addData("Y", follower.pose().y());
        telemetry.addData("Heading", Math.toDegrees(follower.pose().heading()));
        telemetry.addData("Follower Mode", follower.mode());
        telemetry.update();
    }
    @Override
    public void stop() {
        OpModeStorage.autonomousEndPose = follower.pose(); //saves your position in that file
    }
    double rpmToTicksPerSec(double rpm) {
        return (rpm / 60.0) * 28.0;
    }
}
