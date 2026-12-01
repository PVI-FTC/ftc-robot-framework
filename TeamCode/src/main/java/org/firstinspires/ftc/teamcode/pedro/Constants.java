package org.firstinspires.ftc.teamcode.pedro;

import com.pedropathing.algorithm.ForesightConfig;
import com.pedropathing.follower.Follower;
import com.pedropathing.revhub.drivetrains.MecanumConfig;
import com.pedropathing.revhub.localizers.PinpointConfig;
import com.qualcomm.hardware.gobilda.GoBildaPinpointDriver;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.HardwareMap;

import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;

/**
 * Team A Pedro 3 runtime configuration.
 *
 * <p>The former robot-specific values were intentionally removed. Add only the complete Java
 * configurations produced by the current Pedro 3 AutoTune workflow. Until then, runtime follower
 * creation fails closed so an old or guessed configuration cannot move the robot.</p>
 */
public final class Constants {
    /** Complete Team A output from the Pedro 3 Mecanum AutoTuner. */
    public static MecanumConfig drivetrainConfig = new MecanumConfig(c -> {
        c.frontLeftName.set("rearRight");
        c.frontRightName.set("frontLeft");
        c.backLeftName.set("rearLeft");
        c.backRightName.set("frontRight");
        c.frontLeftDirection.set(DcMotorSimple.Direction.REVERSE);
        c.frontRightDirection.set(DcMotorSimple.Direction.FORWARD);
        c.backLeftDirection.set(DcMotorSimple.Direction.REVERSE);
        c.backRightDirection.set(DcMotorSimple.Direction.FORWARD);
    });

    /** Complete Team A output from the Pedro 3 Pinpoint AutoTuner. */
    public static PinpointConfig localizerConfig = new PinpointConfig(c -> {
        c.name.set("pinpointDevice");
        c.podType.set(GoBildaPinpointDriver.GoBildaOdometryPods.goBILDA_4_BAR_POD);
        c.xPodOffset.set(-5.904318741926058);
        c.yPodOffset.set(-5.870701947550136);
        c.xPodDirection.set(GoBildaPinpointDriver.EncoderDirection.FORWARD);
        c.yPodDirection.set(GoBildaPinpointDriver.EncoderDirection.FORWARD);
        c.globalDistanceUnit.set(DistanceUnit.INCH);
        c.offsetUnits.set(DistanceUnit.INCH);
    });

    /** Compile-time placeholder only; replace the entire config with fresh AutoTune output. */
    public static ForesightConfig foresightConfig = new ForesightConfig(c -> {});

    private Constants() {}

    public static Follower create(HardwareMap hardwareMap) {
        throw new IllegalStateException(
                "Team A Pedro 3 runtime is locked. Mecanum and Pinpoint AutoTune results are "
                        + "installed; complete localization verification and Foresight AutoTune.");
    }
}
