package org.firstinspires.ftc.teamcode.robots.teamA;

import com.pedropathing.algorithm.ForesightConfig;
import com.pedropathing.math.Pose;
import com.pedropathing.revhub.drivetrains.MecanumConfig;
import com.pedropathing.revhub.localizers.PinpointConfig;
import org.firstinspires.ftc.teamcode.pedro.Constants;

/** Team A-only Pedro 3 configuration. Powered permissions remain explicit. */
public final class TeamAPedroConfiguration {
    public static final double APPLICATION_MAX_POWER = 0.20;
    private final String missingConfigurationReason;
    private final ForesightConfig foresightConfig;
    private final MecanumConfig mecanumConfig;
    private final PinpointConfig pinpointConfig;
    private final Pose startingPose;
    private final boolean restrictedManualDriveReady;
    private final boolean pathFollowingReady;

    private TeamAPedroConfiguration(String reason, ForesightConfig foresightConfig,
            MecanumConfig mecanumConfig, PinpointConfig pinpointConfig, Pose startingPose,
            boolean manualReady, boolean pathReady) {
        this.missingConfigurationReason = reason;
        this.foresightConfig = foresightConfig;
        this.mecanumConfig = mecanumConfig;
        this.pinpointConfig = pinpointConfig;
        this.startingPose = startingPose;
        this.restrictedManualDriveReady = manualReady;
        this.pathFollowingReady = pathReady;
    }

    public static TeamAPedroConfiguration unconfigured() {
        return new TeamAPedroConfiguration("Team A Pedro hardware configuration has not been recorded.",
                null, null, null, null, false, false);
    }

    public static TeamAPedroConfiguration configured(ForesightConfig foresightConfig,
            MecanumConfig mecanumConfig, PinpointConfig pinpointConfig) {
        if (foresightConfig == null || mecanumConfig == null || pinpointConfig == null) {
            throw new IllegalArgumentException("Pedro 3 configuration needs Foresight, mecanum, and Pinpoint configs.");
        }
        return new TeamAPedroConfiguration(null, foresightConfig, mecanumConfig,
                pinpointConfig, null, false, false);
    }

    public static TeamAPedroConfiguration recordedTeamAConfiguration() {
        return resetForPedro3AutoTune();
    }

    public static TeamAPedroConfiguration restrictedManualTestConfiguration() {
        return resetForPedro3AutoTune();
    }

    /** Uses the current AutoTune results for the new Paths autonomous. */
    public static TeamAPedroConfiguration pathsAutonomousConfiguration() {
        return new TeamAPedroConfiguration(null, Constants.foresightConfig,
                Constants.drivetrainConfig, Constants.localizerConfig, null, false, true);
    }

    private static TeamAPedroConfiguration resetForPedro3AutoTune() {
        return new TeamAPedroConfiguration(
                "Team A Pedro 3 runtime is locked pending combined AutoTune verification.",
                null, null, null, null, false, false);
    }

    public boolean isConfigured() { return missingConfigurationReason == null; }
    public boolean isSafeInitializationReady() { return isConfigured(); }
    public boolean isRestrictedManualDriveReady() { return restrictedManualDriveReady; }
    public boolean isPathFollowingReady() { return pathFollowingReady; }
    public String getMissingConfigurationReason() { return missingConfigurationReason; }
    ForesightConfig getForesightConfig() { requireConfigured(); return foresightConfig; }
    MecanumConfig getMecanumConfig() { requireConfigured(); return mecanumConfig; }
    PinpointConfig getPinpointConfig() { requireConfigured(); return pinpointConfig; }
    Pose getStartingPose() { requireConfigured(); return startingPose; }
    void requireConfigured() {
        if (!isConfigured()) throw new IllegalStateException(missingConfigurationReason);
    }
    void requireRestrictedManualDriveReady() {
        if (!restrictedManualDriveReady) throw new IllegalStateException(
                "Restricted manual drive is locked until safety checks begin.");
    }
    void requirePathFollowingReady() {
        if (!pathFollowingReady) throw new IllegalStateException(
                "Path following is locked until localization and tuning are verified.");
    }
}
