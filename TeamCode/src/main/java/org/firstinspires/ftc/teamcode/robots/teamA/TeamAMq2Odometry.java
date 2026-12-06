package org.firstinspires.ftc.teamcode.robots.teamA;

import com.pedropathing.math.Pose;
import com.pedropathing.revhub.localizers.PinpointLocalizer;
import com.qualcomm.hardware.gobilda.GoBildaPinpointDriver;
import com.qualcomm.robotcore.hardware.HardwareMap;
import org.firstinspires.ftc.teamcode.common.localization.PoseEstimate;
import org.firstinspires.ftc.teamcode.pedro.Constants;

/** Owns MQ2's Pinpoint setup and field pose readings. */
final class TeamAMq2Odometry {
    private Pose startPose = TeamARobot.Mq2StartPosition.TEST_1.pose;
    private GoBildaPinpointDriver pinpoint;
    private PinpointLocalizer localizer;
    private boolean poseSeeded;
    private String status = "Not initialized";
    private PoseEstimate pose = PoseEstimate.unavailable();

    void initialize(HardwareMap hardwareMap) {
        pinpoint = hardwareMap.tryGet(GoBildaPinpointDriver.class, Constants.localizerConfig.name.get());
        if (pinpoint == null) {
            status = "Pinpoint missing";
            return;
        }
        // Pedro applies the tuned pod settings and recalibrates the IMU during INIT.
        localizer = new PinpointLocalizer(hardwareMap, Constants.localizerConfig);
        update();
    }

    void update() {
        if (localizer == null) return;

        localizer.update();
        GoBildaPinpointDriver.DeviceStatus deviceStatus = pinpoint.getDeviceStatus();
        status = deviceStatus.name();
        pose = PoseEstimate.unavailable();
        if (deviceStatus != GoBildaPinpointDriver.DeviceStatus.READY) return;

        if (!poseSeeded) {
            localizer.setPose(startPose);
            poseSeeded = true;
        }
        Pose reading = localizer.pose();
        if (Double.isFinite(reading.x()) && Double.isFinite(reading.y())
                && Double.isFinite(reading.heading())) {
            pose = PoseEstimate.available(reading.x(), reading.y(), reading.heading());
        } else {
            status = "Invalid pose";
        }
    }

    void applyStartPose(Pose selectedPose) {
        startPose = selectedPose;
        poseSeeded = false;
        pose = PoseEstimate.unavailable();
        update();
    }

    boolean isWaitingForStartPose() {
        return localizer != null && !poseSeeded;
    }

    PoseEstimate getPose() {
        return pose;
    }

    String getStatus() {
        return status;
    }
}
