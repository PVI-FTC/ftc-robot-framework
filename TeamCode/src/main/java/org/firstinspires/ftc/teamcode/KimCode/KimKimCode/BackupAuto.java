package org.firstinspires.ftc.teamcode.KimCode.KimKimCode;

import com.pedropathing.api.Paths;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.pedropathing.follower.Follower;
import org.firstinspires.ftc.teamcode.pedro.Constants;
import com.pedropathing.api.PoseFactory;
import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;
import com.pedropathing.ivy.Scheduler;
import static com.pedropathing.ivy.Scheduler.schedule;
import static com.pedropathing.ivy.pedro.PedroCommands.follow;
import com.pedropathing.ivy.Command;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.PIDFCoefficients;
import com.qualcomm.robotcore.util.ElapsedTime;
import static com.pedropathing.ivy.Scheduler.schedule;
import static com.pedropathing.ivy.groups.Groups.sequential;
import static java.lang.Thread.sleep;

@Autonomous(name = "Backup Auto", group = "KimCode")
public class BackupAuto extends OpMode {
    private Follower follower;
    private final PoseFactory p = PoseFactory.degrees();
    private DcMotorEx outtake;
    private DcMotorEx intake;
    private DcMotorEx transfer;
    private final ElapsedTime timer = new ElapsedTime();

    //Poses---------------------------------
    private final Pose Start = p.of(9.7, 132, 270);
    private final Pose OneStart = Start;
    private final Pose OneEnd = p.of(29.93, 113, 270);
    private final Pose TwoStart = OneEnd;
    private final Pose TwoEnd = p.of(14.47, 127.91, 320);
    private final Pose ThreeStart = TwoEnd;
    private final Pose Park = p.of(14.55, 122.62, 0);

    //--------------------------------------

    //Paths---------------------------------
    public Path Path1(){
        return Paths.line(OneStart, OneEnd).constant(Start);
    }
    public Path Path2() {
        return Paths.line(TwoStart, TwoEnd).linear(TwoStart, TwoEnd);
    }
    public Path Path3() {
        return Paths.line(ThreeStart, Park).linear(ThreeStart, Park);
    }
    //----------------------------------------

    //COMMANDS-------------------------------------
    Command Shoot = Command.build()
            .setStart(() -> {
                timer.reset();
                outtake.setVelocity(1026.7);
            })
            .setExecute(() -> {
                if (timer.seconds() >= 3.0) {
                    intake.setPower(1);
                    transfer.setPower(0.7);
                }
            })
            .setDone(() -> timer.seconds() >= 8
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
                follow(follower, Path2()),
                Shoot,
                follow(follower, Path3())
        );
    }
    //--------------------------------

    @Override
    public void init() {
        follower = Constants.create(hardwareMap);
        follower.setPose(Start);
        Scheduler.reset();
        follower.update();

        outtake = hardwareMap.get(DcMotorEx.class, "outtake");
        intake = hardwareMap.get(DcMotorEx.class, "intake");
        transfer = hardwareMap.get(DcMotorEx.class, "transfer");
        outtake.setDirection(DcMotorSimple.Direction.FORWARD);
        intake.setDirection(DcMotorSimple.Direction.FORWARD);
        transfer.setDirection(DcMotorSimple.Direction.FORWARD);
        outtake.setMode(DcMotor.RunMode.RUN_USING_ENCODER);

        PIDFCoefficients pidfCoefficients = new PIDFCoefficients(100, 0, 0, 18);
        outtake.setPIDFCoefficients(DcMotor.RunMode.RUN_USING_ENCODER, pidfCoefficients);
        outtake.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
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
}
