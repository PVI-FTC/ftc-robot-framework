package org.firstinspires.ftc.teamcode.robots.teamA;

import com.pedropathing.controllers.Controller;
import com.pedropathing.utils.Angle;
import org.firstinspires.ftc.teamcode.common.hardware.DriveHardware;
import org.firstinspires.ftc.teamcode.common.localization.PoseEstimate;
import org.firstinspires.ftc.teamcode.common.subsystems.drive.MecanumDriveController;
import org.firstinspires.ftc.teamcode.pedro.Constants;
import org.firstinspires.ftc.teamcode.robots.teamA.TeamARobot.FirstStartHive;

/** Adds hive heading feedback to MQ2's existing robot-relative mecanum drive. */
final class TeamAMq2DriveController extends MecanumDriveController {
    private FirstStartHive selectedHive = FirstStartHive.HIVE_1;

    private final TeamAMq2Odometry odometry;
    private final Controller headingFeedback = Constants.foresightConfig.headingFeedback.get();
    private boolean aimLocked;

    TeamAMq2DriveController(DriveHardware driveHardware, TeamAMq2Odometry odometry) {
        super(driveHardware);
        this.odometry = odometry;
    }

    void toggleAimLock() {
        aimLocked = !aimLocked && odometry.getPose().isAvailable();
        headingFeedback.reset();
    }

    boolean isAimLocked() {
        return aimLocked;
    }

    void selectHive(FirstStartHive hive) {
        if (!aimLocked) {
            selectedHive = hive;
        }
    }

    FirstStartHive getSelectedHive() {
        return selectedHive;
    }

    @Override
    public void updateManualDrive(double forward, double strafe, double rotate) {
        odometry.update();
        if (odometry.isWaitingForStartPose()) {
            super.stop();
            return;
        }

        PoseEstimate pose = odometry.getPose();
        if (!pose.isAvailable()) aimLocked = false;
        if (aimLocked) {
            rotate = aimRotation(pose);
        }
        super.updateManualDrive(forward, strafe, rotate);
    }

    private double aimRotation(PoseEstimate pose) {
        double dx = selectedHive.x - pose.getXInches();
        double dy = selectedHive.y - pose.getYInches();
        // The bearing is undefined at the target.
        if (Math.hypot(dx, dy) < 1e-6) return 0.0;

        double error = Angle.normalizeSigned(Math.atan2(dy, dx) - pose.getHeadingRadians());
        double ccwPower = headingFeedback.calculate(0.0, error);
        // MQ2's positive rotation command is clockwise, opposite Pedro's heading.
        return Math.max(-1.0, Math.min(1.0, -ccwPower));
    }

    @Override
    public PoseEstimate getPoseEstimate() {
        return odometry.getPose();
    }
}
