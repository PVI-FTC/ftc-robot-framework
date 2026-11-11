package org.firstinspires.ftc.teamcode.KimCode.ClaudeKimCode;

import com.pedropathing.api.Paths;
import com.pedropathing.follower.Follower;
import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.teamcode.pedro.Constants;

/**
 * Claude Corner Lock Auto: drive from the Claude Hive Auto start to the field corner nearest our
 * raised CELL, pointing at that CELL, then let the Limelight lock on to it.
 *
 * <p>The robot starts against its own wall, beside its LOADING ZONE, like {@link ClaudeHiveAuto}.
 * The raised CELL at the start of a match is the one at x = +11 (written for Red), so the nearest
 * corner is the +x corner on our own wall. A FLOWER stands against our wall at about x = 23, so
 * the robot first drives away from the wall to {@link #OFF_WALL_X_INCHES}, then diagonally into
 * the corner. It turns toward the CELL while it drives, so it arrives already pointing at it.</p>
 *
 * <p>Pedro's part ends in the corner. From then on the Limelight takes over: each time it sees
 * all four of the CELL's tags off center, the robot turns in place to center them, and it keeps
 * doing this until AUTO ends. Nothing is fired. At {@link #HARD_STOP_SECONDS} the robot stops, so
 * it is still when AUTO ends.</p>
 *
 * <p>{@link ClaudeCornerLockAutoRed} and {@link ClaudeCornerLockAutoBlue} only choose the
 * alliance. Nothing waits or sleeps. Like {@link HiveAuto}, this OpMode owns its follower
 * directly; see "KimCode Hive Auto exception" in ARCHITECTURE.md.</p>
 */
public abstract class ClaudeCornerLockAuto extends OpMode {
    private enum Stage { DRIVE_TO_CORNER, LOCK_ON, DONE }

    /**
     * PLACEHOLDER: where the robot goes to get clear of our wall's FLOWER (x about 23, against
     * the wall) before heading into the corner. Written for Red.
     */
    private static final double OFF_WALL_X_INCHES = 12.0;
    private static final double OFF_WALL_Y_INCHES = -48.0;
    /**
     * PLACEHOLDER: the robot's center in the corner, written for Red. Turned about 45 degrees, an
     * 18 inch robot reaches about 12.7 inches from its center, so this keeps it off both walls
     * (at 70.5) with a little room for path error.
     */
    private static final double CORNER_X_INCHES = 56.0;
    private static final double CORNER_Y_INCHES = -56.0;

    /** PLACEHOLDER: share of top speed for the drive. Kept low for first runs. */
    private static final double PATH_SPEED_FRACTION = 0.30;
    /** PLACEHOLDER: how close to the CELL's center counts as locked on. */
    private static final double LOCK_TOLERANCE_DEGREES = 2.0;
    /** Gives each turn time to finish, and the camera time to see it, before the next one. */
    private static final double LOCK_CORRECTION_SECONDS = 0.25;
    /**
     * PLACEHOLDER, tune on the real robot: seconds after START. The robot stops here, so it is
     * motionless when AUTO ends at 30 s.
     */
    private static final double HARD_STOP_SECONDS = 29.5;

    private final ElapsedTime matchTimer = new ElapsedTime();
    private final ElapsedTime correctionTimer = new ElapsedTime();
    private final StringBuilder stageTimes = new StringBuilder();
    private Follower follower;
    private KimHiveVision vision;
    private Stage stage = Stage.DRIVE_TO_CORNER;

    /** The points the robot drives through, one straight path to each. */
    private Pose[] route = new Pose[0];
    private int routeIndex;

    /** True while all four tags are seen and centered within the tolerance. */
    private boolean locked;

    /** Which alliance this OpMode plays. */
    protected abstract HiveField.Alliance alliance();

    @Override
    public void init() {
        follower = Constants.create(hardwareMap);
        follower.holdEnd.set(true);
        follower.setPose(startPose());
        vision = new KimHiveVision(hardwareMap, alliance());
        vision.start();
        telemetry.addData("Claude Corner Lock Auto", "%s, ready", alliance());
        telemetry.addData("Limelight found", vision.isAvailable());
        telemetry.update();
    }

    @Override
    public void start() {
        // Every time in this OpMode counts from START, not from INIT.
        matchTimer.reset();
        // Set again because the Pinpoint may have still been starting up during init.
        follower.setPose(startPose());
        enterStage(Stage.DRIVE_TO_CORNER);
        double cornerHeading = headingToRaisedCellDegrees();
        route = new Pose[] {
                HiveField.pose(alliance(), OFF_WALL_X_INCHES, OFF_WALL_Y_INCHES, cornerHeading),
                HiveField.pose(alliance(), CORNER_X_INCHES, CORNER_Y_INCHES, cornerHeading)
        };
        routeIndex = 0;
        // The follower only learns the new pose on its next update, so name the start here.
        drive(startPose(), route[0]);
    }

    @Override
    public void loop() {
        if (stage != Stage.DONE && matchTimer.seconds() >= HARD_STOP_SECONDS) {
            enterStage(Stage.DONE);
            follower.stop();
        }
        switch (stage) {
            case DRIVE_TO_CORNER:
                if (isRouteFinished()) {
                    enterStage(Stage.LOCK_ON);
                    correctionTimer.reset();
                }
                break;
            case LOCK_ON:
                runLockOn();
                break;
            case DONE:
            default:
                break;
        }
        follower.update();
        publishTelemetry();
    }

    @Override
    public void stop() {
        if (follower != null) {
            // Follower.stop() only changes its mode. The motors stop on the update() after it.
            follower.stop();
            follower.update();
        }
        if (vision != null) {
            vision.stop();
        }
    }

    /** In the corner: turns in place to keep the raised CELL's tags centered. */
    private void runLockOn() {
        Pose pose = follower.pose();
        vision.update(pose);
        KimHiveVision.CellView cell = vision.startRaisedCell();
        // The four tags span 13 inches, so only all of them together show the CELL's center.
        boolean allTagsSeen = cell.tagCount() == KimHiveVision.TAGS_PER_CELL;
        locked = allTagsSeen && Math.abs(cell.targetXDegrees()) <= LOCK_TOLERANCE_DEGREES;
        if (allTagsSeen && !locked && correctionTimer.seconds() >= LOCK_CORRECTION_SECONDS) {
            correctionTimer.reset();
            // A tag to the right has a positive angle, and turning right lowers the heading.
            follower.hold(pose.withHeading(
                    pose.heading() - Math.toRadians(cell.targetXDegrees())));
        }
    }

    /** Moves on to the next point when a path ends. True once the last point is reached. */
    private boolean isRouteFinished() {
        if (follower.following()) {
            return false;
        }
        routeIndex++;
        if (routeIndex < route.length) {
            drive(follower.pose(), route[routeIndex]);
            return false;
        }
        return true;
    }

    private void drive(Pose from, Pose target) {
        Path path = Paths.line(from, target).linear(from, target)
                .with(Constants.foresightConfig.maxPathSpeed.at(PATH_SPEED_FRACTION));
        follower.follow(path);
    }

    private void enterStage(Stage newStage) {
        stage = newStage;
        stageTimes.append(String.format("%s %.1f  ", newStage, matchTimer.seconds()));
    }

    /** The heading, written for Red, that points the robot from the corner at the raised CELL. */
    private static double headingToRaisedCellDegrees() {
        return Math.toDegrees(Math.atan2(HiveField.CELL_Y_INCHES - CORNER_Y_INCHES,
                HiveField.START_RAISED_CELL_X_INCHES - CORNER_X_INCHES));
    }

    private Pose startPose() {
        return HiveField.pose(alliance(), HiveField.START_X_INCHES, HiveField.START_Y_INCHES,
                HiveField.FACING_HIVE_DEGREES);
    }

    private void publishTelemetry() {
        Pose pose = follower.pose();
        KimHiveVision.CellView cell = vision.startRaisedCell();
        telemetry.addData("Alliance", alliance());
        telemetry.addData("Stage", stage);
        telemetry.addData("Time", "%.1f s", matchTimer.seconds());
        telemetry.addData("Pose", "(%.1f, %.1f, %.0f deg)", pose.x(), pose.y(),
                Math.toDegrees(pose.heading()));
        telemetry.addData("Raised CELL tags seen", cell.tagCount());
        telemetry.addData("Off center", cell.isVisible()
                ? String.format("%.1f deg", cell.targetXDegrees()) : "not seen");
        telemetry.addData("Locked on", locked);
        telemetry.addData("Stage times", stageTimes);
        telemetry.update();
    }
}
