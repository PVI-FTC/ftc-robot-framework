package org.firstinspires.ftc.teamcode.pedro;

import com.pedropathing.algorithm.ForesightConfig;
import com.pedropathing.controllers.Controller;
import com.pedropathing.follower.Follower;
import com.pedropathing.math.Matrix;
import com.pedropathing.math.Vector2D;
import com.pedropathing.revhub.drivetrains.MecanumConfig;
import com.pedropathing.revhub.localizers.PinpointConfig;
import com.qualcomm.hardware.gobilda.GoBildaPinpointDriver;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.HardwareMap;

import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;

/**
 * Team A Pedro 3 runtime configuration.
 *
 * <p>AutoTune verification uses the three generated configs below. Runtime follower creation
 * is gated on the results of those tests.</p>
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

    /** Complete Team A output from the Pedro 3 Foresight AutoTuner. */
    public static ForesightConfig foresightConfig = new ForesightConfig(c -> {
        Controller primaryTranslationalForward = Controller.proportional(0.47303606303251305);
        Controller secondaryTranslationalForward = Controller.proportional(0.1747741855341196);
        Controller primaryTranslationalLateral = Controller.proportional(0.35521876666516805);
        Controller secondaryTranslationalLateral = Controller.proportional(0.13124384266252465);

        c.forwardTranslational.set(Controller.piecewise(secondaryTranslationalForward)
                .put(2.5, primaryTranslationalForward));
        c.strafeTranslational.set(Controller.piecewise(secondaryTranslationalLateral)
                .put(2.5, primaryTranslationalLateral));

        c.coast.set(Controller.proportionalFeedforward(0.01754156899219176));
        c.brake.set(Controller.proportionalFeedforward(0.014910333643362996));

        c.headingFeedback.set(Controller.proportional(3.764382024182608));
        c.headingBrakeCoefficients.set(Vector2D.cartesian(0.04388840475928047, 0.007361621018133507));

        c.linearBrakeCoefficients.set(Matrix.diag(0.06551784542706066, 0.04098537134426101));
        c.quadraticBrakeCoefficients.set(Matrix.diag(0.002531201491245371, 0.002506795654873363));

        c.maxAchievableForwardVelocity.set(60.96541148422688);
        c.maxAchievableStrafeVelocity.set(47.41943668467914);
        c.naturalForwardDeceleration.set(35.11737137932863);
        c.naturalStrafeDeceleration.set(67.88173272299426);
    });

    private Constants() {}

    public static Follower create(HardwareMap hardwareMap) {
        throw new IllegalStateException(
                "Team A Pedro 3 runtime is locked pending combined AutoTune verification.");
    }
}
