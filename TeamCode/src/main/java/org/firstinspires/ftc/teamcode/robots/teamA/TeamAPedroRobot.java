package org.firstinspires.ftc.teamcode.robots.teamA;

import com.qualcomm.robotcore.hardware.HardwareMap;
import org.firstinspires.ftc.teamcode.common.localization.PoseEstimate;
import org.firstinspires.ftc.teamcode.common.subsystems.drive.DriveSubsystem;
import org.firstinspires.ftc.teamcode.core.robot.Robot;

/** Separate Team A Pedro pilot composition. It never initializes the baseline DriveHardware wrapper. */
public class TeamAPedroRobot extends Robot {
    private final TeamAPedroConfiguration configuration;
    private final TeamAPedroFollowerFactory followerFactory;
    private final TeamAPedroDriveController driveController;
    private final DriveSubsystem driveSubsystem;
    private final TeamAMechanismHardware mechanismHardware = new TeamAMechanismHardware();
    private static final double AUTO_POLLEN_LAUNCH_TICKS_PER_SECOND = 1550.0;
    private final TeamAOuttakeSubsystem outtakes =
            new TeamAOuttakeSubsystem(mechanismHardware, AUTO_POLLEN_LAUNCH_TICKS_PER_SECOND);
    private boolean hardwareInitialized;

    public TeamAPedroRobot() {
        this(TeamAPedroConfiguration.recordedTeamAConfiguration(), new TeamAPedroFollowerFactory());
    }
    public TeamAPedroRobot(TeamAPedroConfiguration configuration, TeamAPedroFollowerFactory followerFactory) {
        if (configuration == null || followerFactory == null) throw new IllegalArgumentException("Team A Pedro robot needs configuration and follower factory.");
        this.configuration = configuration;
        this.followerFactory = followerFactory;
        driveController = new TeamAPedroDriveController();
        driveSubsystem = new DriveSubsystem(driveController);
        registerSubsystem(driveSubsystem);
        registerSubsystem(outtakes);
    }
    public void initialize(HardwareMap hardwareMap) {
        if (hardwareInitialized) return;
        configuration.requireConfigured();
        driveController.setFollower(followerFactory.create(hardwareMap, configuration));
        hardwareInitialized = true;
        super.initialize();
    }
    public void drive(double forward, double strafe, double rotate) { driveSubsystem.drive(forward, strafe, rotate); }
    public void enableManualDrive() {
        driveSubsystem.disableDrive();
        configuration.requireRestrictedManualDriveReady();
        driveSubsystem.enableManualDrive();
    }
    /** Sets the localizer to the selected path's declared start while keeping drive disabled. */
    public void preparePath(TeamAPedroPathRoute route) {
        driveSubsystem.disableDrive();
        configuration.requirePathFollowingReady();
        driveController.preparePath(route);
    }

    /** Starts a selected Team A path through the existing drive-mode request seam. */
    public void startPath(TeamAPedroPathRoute route) {
        configuration.requirePathFollowingReady();
        driveController.startPath(route);
        driveSubsystem.enablePathFollowing();
    }

    /** Enables updates for a path already requested through a narrow Team A Robot method. */
    public void enablePathFollowing() {
        driveSubsystem.disableDrive();
        configuration.requirePathFollowingReady();
        driveSubsystem.enablePathFollowing();
    }
    public void cancelPathFollowing() { driveSubsystem.stop(); }

    /** Configures the shooter and requests the autonomous launch velocity. */
    public void startPollenLaunch(HardwareMap hardwareMap) {
        mechanismHardware.initializePollenHardware(hardwareMap);
        outtakes.requestPollenLaunch();
    }

    public void startPollenFeed() { outtakes.startAutonomousPollenFeed(); }

    public void stopPollenFeed() { outtakes.stopAutonomousPollenFeed(); }

    public void stopPollenShot() { outtakes.stopAutonomousPollenShot(); }

    @Override
    protected void onStop() {
        mechanismHardware.stop();
    }
    public void disableDrive() { driveSubsystem.disableDrive(); }
    public boolean isPathFollowingActive() { return driveSubsystem.isPathFollowingActive(); }
    public boolean isPathFollowingComplete() { return !driveSubsystem.isPathFollowingActive(); }
    public PoseEstimate getPoseEstimate() { return driveSubsystem.getPoseEstimate(); }
    public String getDriveStateName() { return driveSubsystem.getCurrentStateName(); }
    public boolean isSafeInitializationReady() { return configuration.isSafeInitializationReady(); }
    public boolean isRestrictedManualDriveReady() { return configuration.isRestrictedManualDriveReady(); }
    public boolean isPathFollowingReady() { return configuration.isPathFollowingReady(); }
}
