package org.firstinspires.ftc.teamcode.KimCode.ClaudeKimCode;

import static com.pedropathing.api.Paths.line;
import static com.pedropathing.api.Paths.path;

import com.pedropathing.drivetrain.DrivePowers;
import com.pedropathing.follower.Follower;
import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.teamcode.pedro.Constants;

/**
 * Claude Corner Lock Auto: drive from the Claude Hive Auto start to the field corner nearest our
 * raised CELL, pointing at that CELL, let the Limelight move the robot to a spot to score from,
 * fire the preloaded balls, and park.
 *
 * <p>The robot starts against its own wall, beside its LOADING ZONE, like {@link ClaudeHiveAuto}.
 * The raised CELL at the start of a match is the one at x = +11 (written for Red), so the nearest
 * corner is the +x corner on our own wall. A FLOWER stands against our wall at about x = 23, so
 * the robot first drives away from the wall to {@link #OFF_WALL_X_INCHES}, then diagonally into
 * the corner. It turns toward the CELL while it drives, so it arrives already pointing at it.</p>
 *
 * <p>Pedro pathing ends in the corner. From then on the Limelight drives the robot, through
 * Pedro's manual mode, which sets drive powers without following a path. Every loop, the CELL's
 * tags tell the robot where the CELL is: their angle gives the direction and their height in the
 * picture gives the distance. The robot drives (forward and sideways) to the spot
 * {@link #IN_FRONT_OF_CELL_INCHES} straight out from the CELL's opening, and turns to keep the
 * tags centered, so it ends up right in front of the CELL, facing into it. While it drives, the
 * launcher wheel spins up to the speed for the distance the Limelight reads. When it is there and
 * centered, it holds still and fires the {@link #PRELOADED_BALLS} preloaded balls.</p>
 *
 * <p>Pedro pathing comes back to park the robot in the LOADING ZONE:</p>
 * <ul>
 *   <li>After the last ball is fired.</li>
 *   <li>If the Limelight sees none of the CELL's tags for {@link #NO_TAGS_TIME_LIMIT_SECONDS}.</li>
 *   <li>At {@link #EMERGENCY_RETURN_SECONDS}, wherever the robot is (on its way to the corner,
 *       moving with the Limelight, or firing), at {@link #EMERGENCY_PATH_SPEED_FRACTION}.</li>
 * </ul>
 * <p>A robot past the off-wall spot goes back out through it first, so it misses the FLOWER.</p>
 * <p>At {@link #HARD_STOP_SECONDS} the robot stops wherever it is, so it is still when AUTO
 * ends.</p>
 *
 * <p>{@link ClaudeCornerLockAutoRed} and {@link ClaudeCornerLockAutoBlue} only choose the
 * alliance. Nothing waits or sleeps. Like {@link HiveAuto}, this OpMode owns its follower
 * directly; see "KimCode Hive Auto exception" in ARCHITECTURE.md.</p>
 */
public abstract class ClaudeCornerLockAuto extends OpMode {
    private enum Stage {
        DRIVE_TO_CORNER, LIMELIGHT_POSITION, LAUNCH, RETURN, EMERGENCY_RETURN, DONE
    }

    private static final int PRELOADED_BALLS = 4;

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
    /**
     * PLACEHOLDER: how far straight out from the CELL's opening the robot stops to score (robot
     * center to the CELL's tags), written for Red: the CELL is at x = 11. Found in the test
     * harness, whose launcher numbers are all guesses: from 41 in, every shot clipped the bottom
     * edge of the opening; from here (the robot settles near x = 53) all 4 go in. The working
     * range there is only about half an inch, so find this again on the real robot.
     */
    private static final double IN_FRONT_OF_CELL_INCHES = 41.65;
    /** PLACEHOLDER: how close to the CELL's center the robot must point to be in position. */
    private static final double AIM_TOLERANCE_DEGREES = 2.0;
    /** PLACEHOLDER: how close to the spot in front of the CELL the robot must be. */
    private static final double POSITION_TOLERANCE_INCHES = 2.0;
    /** PLACEHOLDER: turn power for each degree the tags are off center. */
    private static final double TURN_POWER_PER_DEGREE = 0.02;
    /** PLACEHOLDER: drive power for each inch the robot is from the spot in front of the CELL. */
    private static final double DRIVE_POWER_PER_INCH = 0.03;
    /** PLACEHOLDER: the most turn or drive power the Limelight may use. */
    private static final double MAX_LIMELIGHT_POWER = 0.30;
    /**
     * PLACEHOLDER: after Pedro ends, if the Limelight sees none of the CELL's tags for this long,
     * the robot gives up and parks.
     */
    private static final double NO_TAGS_TIME_LIMIT_SECONDS = 3.0;
    /**
     * PLACEHOLDER, tune on the real robot: seconds after START. If the robot isn't parking yet, it
     * parks now, at {@link #EMERGENCY_PATH_SPEED_FRACTION}.
     */
    private static final double EMERGENCY_RETURN_SECONDS = 26.0;
    /** PLACEHOLDER, tune on the real robot: share of top speed for the emergency return. */
    private static final double EMERGENCY_PATH_SPEED_FRACTION = 1.0;
    /**
     * PLACEHOLDER, tune on the real robot: seconds after START. The robot stops here, so it is
     * motionless when AUTO ends at 30 s.
     */
    private static final double HARD_STOP_SECONDS = 29.5;

    private final ElapsedTime matchTimer = new ElapsedTime();
    /** Time since the Limelight last saw any of the CELL's tags. */
    private final ElapsedTime noTagsTimer = new ElapsedTime();
    private final StringBuilder stageTimes = new StringBuilder();
    private Follower follower;
    private KimHiveVision vision;
    private KimLauncher launcher;
    private Stage stage = Stage.DRIVE_TO_CORNER;

    /** True while the Limelight says the robot is centered and at the scoring distance. */
    private boolean inPosition;
    /** The latest distance to the CELL from the Limelight, or NaN before the first one. */
    private double cellDistanceInches = Double.NaN;

    /** Which alliance this OpMode plays. */
    protected abstract HiveField.Alliance alliance();

    @Override
    public void init() {
        follower = Constants.create(hardwareMap);
        follower.holdEnd.set(true);
        follower.setPose(startPose());
        vision = new KimHiveVision(hardwareMap, alliance());
        vision.start();
        launcher = new KimLauncher(hardwareMap);
        telemetry.addData("Claude Corner Lock Auto", "%s, ready", alliance());
        telemetry.addData("Limelight found", vision.isAvailable());
        telemetry.addData("Launcher and intake found", launcher.isAvailable());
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
        // The follower only learns the new pose on its next update, so name the start here.
        followLines(PATH_SPEED_FRACTION, startPose(),
                HiveField.pose(alliance(), OFF_WALL_X_INCHES, OFF_WALL_Y_INCHES, cornerHeading),
                HiveField.pose(alliance(), CORNER_X_INCHES, CORNER_Y_INCHES, cornerHeading));
    }

    @Override
    public void loop() {
        checkClock();
        switch (stage) {
            case DRIVE_TO_CORNER:
                if (!follower.isBusy()) {
                    // Pedro pathing ends here; the Limelight drives from now on.
                    enterStage(Stage.LIMELIGHT_POSITION);
                    noTagsTimer.reset();
                }
                break;
            case LIMELIGHT_POSITION:
                runLimelightPosition();
                break;
            case LAUNCH:
                if (launcher.isDoneFiring()) {
                    enterReturn(Stage.RETURN, PATH_SPEED_FRACTION);
                }
                break;
            case RETURN:
            case EMERGENCY_RETURN:
                if (!follower.isBusy()) {
                    enterDone();
                }
                break;
            case DONE:
            default:
                break;
        }
        launcher.update();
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
        if (launcher != null) {
            launcher.stop();
        }
    }

    /**
     * The clock outranks every stage. At {@link #EMERGENCY_RETURN_SECONDS}, a robot that isn't
     * already parking stops firing, switches back to Pedro pathing, and parks.
     */
    private void checkClock() {
        double seconds = matchTimer.seconds();
        if (stage == Stage.DONE) {
            return;
        }
        if (seconds >= HARD_STOP_SECONDS) {
            enterDone();
        } else if (seconds >= EMERGENCY_RETURN_SECONDS
                && stage != Stage.RETURN && stage != Stage.EMERGENCY_RETURN) {
            enterReturn(Stage.EMERGENCY_RETURN, EMERGENCY_PATH_SPEED_FRACTION);
        }
    }

    /**
     * After Pedro: the Limelight drives the robot, through Pedro's manual mode, to the spot
     * {@link #IN_FRONT_OF_CELL_INCHES} straight out from the CELL's opening, turning to keep the
     * tags centered, and fires once it is there. With no tags seen for
     * {@link #NO_TAGS_TIME_LIMIT_SECONDS}, Pedro pathing parks the robot instead.
     */
    private void runLimelightPosition() {
        vision.update(follower.pose());
        KimHiveVision.CellView cell = vision.startRaisedCell();
        if (!cell.isVisible()) {
            inPosition = false;
            follower.manual(DrivePowers.zero());
            if (noTagsTimer.seconds() >= NO_TAGS_TIME_LIMIT_SECONDS) {
                enterReturn(Stage.RETURN, PATH_SPEED_FRACTION);
            }
            return;
        }
        noTagsTimer.reset();

        double cameraDistance = HiveCellFinder.distanceToRaisedTagInches(cell.targetYDegrees());
        if (Double.isNaN(cameraDistance)) {
            follower.manual(DrivePowers.zero());
            return;
        }
        cellDistanceInches = cameraDistance + HiveField.CAMERA_FORWARD_INCHES;
        // Spins up on the way, so the wheel is ready when the robot gets there.
        launcher.spinUpTo(HiveShotTable.speedForDistance(cellDistanceInches));

        Pose pose = follower.pose();
        double aimError = cell.targetXDegrees();
        Pose spot = scoringSpot(pose, cameraDistance, aimError);
        double errorX = spot.x() - pose.x();
        double errorY = spot.y() - pose.y();
        double distanceToSpot = Math.hypot(errorX, errorY);

        // The four tags span 13 inches, so only all of them together show the CELL's center.
        boolean allTagsSeen = cell.tagCount() == KimHiveVision.TAGS_PER_CELL;
        inPosition = allTagsSeen
                && Math.abs(aimError) <= AIM_TOLERANCE_DEGREES
                && distanceToSpot <= POSITION_TOLERANCE_INCHES;
        if (inPosition) {
            enterLaunch();
            return;
        }

        follower.manual(powersToward(pose.heading(), errorX, errorY, aimError));
    }

    /**
     * The spot {@link #IN_FRONT_OF_CELL_INCHES} straight out from the CELL's opening, from where
     * the camera is and where it sees the tags. A tag to the right has a positive angle, which is
     * a smaller heading.
     */
    private Pose scoringSpot(Pose pose, double cameraDistance, double aimError) {
        double heading = pose.heading();
        double cameraX = pose.x() + HiveField.CAMERA_FORWARD_INCHES * Math.cos(heading);
        double cameraY = pose.y() + HiveField.CAMERA_FORWARD_INCHES * Math.sin(heading);
        double toTags = heading - Math.toRadians(aimError);
        double tagsX = cameraX + cameraDistance * Math.cos(toTags);
        double tagsY = cameraY + cameraDistance * Math.sin(toTags);
        // Written for Red, the raised CELL opens toward +x.
        return new Pose(tagsX + HiveField.redFrame(alliance(), IN_FRONT_OF_CELL_INCHES), tagsY, 0.0);
    }

    /**
     * Drive powers for Pedro's manual mode: toward the scoring spot, which is {@code errorX} and
     * {@code errorY} away on the field, while turning to center the tags.
     */
    private static DrivePowers powersToward(double heading, double errorX, double errorY,
            double aimError) {
        // Turns the field error into the robot's own forward and left.
        double forward = errorX * Math.cos(heading) + errorY * Math.sin(heading);
        double left = -errorX * Math.sin(heading) + errorY * Math.cos(heading);
        double distanceToSpot = Math.hypot(errorX, errorY);
        double drivePower = Math.min(MAX_LIMELIGHT_POWER, distanceToSpot * DRIVE_POWER_PER_INCH);
        double scale = distanceToSpot > POSITION_TOLERANCE_INCHES
                ? drivePower / distanceToSpot : 0.0;
        double turn = 0.0;
        if (Math.abs(aimError) > AIM_TOLERANCE_DEGREES) {
            // A negative turn turns right, toward a tag on the right.
            turn = limit(-aimError * TURN_POWER_PER_DEGREE);
        }
        return new DrivePowers(forward * scale, left * scale, turn);
    }

    /** Holds still in the scoring spot and fires the preloaded balls. */
    private void enterLaunch() {
        enterStage(Stage.LAUNCH);
        follower.manual(DrivePowers.zero());
        launcher.fire(PRELOADED_BALLS);
    }

    /** Keeps a Limelight power between -MAX_LIMELIGHT_POWER and MAX_LIMELIGHT_POWER. */
    private static double limit(double power) {
        return Math.max(-MAX_LIMELIGHT_POWER, Math.min(MAX_LIMELIGHT_POWER, power));
    }

    /**
     * Drives to the LOADING ZONE, facing the HIVE. A robot past the off-wall spot (toward the
     * corner) goes back through it first, so it misses our wall's FLOWER.
     */
    private void enterReturn(Stage returnStage, double speedFraction) {
        enterStage(returnStage);
        inPosition = false;
        launcher.stop();
        Pose pose = follower.pose();
        Pose park = HiveField.pose(alliance(), HiveField.PARK_X_INCHES, HiveField.PARK_Y_INCHES,
                HiveField.FACING_HIVE_DEGREES);
        if (HiveField.redFrame(alliance(), pose.x()) > OFF_WALL_X_INCHES) {
            Pose offWall = HiveField.pose(alliance(), OFF_WALL_X_INCHES, OFF_WALL_Y_INCHES,
                    HiveField.FACING_HIVE_DEGREES);
            followLines(speedFraction, pose, offWall, park);
        } else {
            followLines(speedFraction, pose, park);
        }
    }

    private void enterDone() {
        enterStage(Stage.DONE);
        launcher.stop();
        follower.stop();
    }

    /**
     * Follows one Pedro path through these points, as the Pedro Pathing docs build one: a
     * straight line to each point, turning evenly between their headings, at this share of top
     * speed. {@code follower.isBusy()} is false once the robot has stopped at the last point.
     */
    private void followLines(double speedFraction, Pose... points) {
        Path[] lines = new Path[points.length - 1];
        for (int i = 0; i < lines.length; i++) {
            lines[i] = line(points[i], points[i + 1]).linear(points[i], points[i + 1]);
        }
        follower.follow(path(lines).with(Constants.foresightConfig.maxPathSpeed.at(speedFraction)));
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
        telemetry.addData("Distance to CELL", Double.isNaN(cellDistanceInches)
                ? "not seen" : String.format("%.1f in", cellDistanceInches));
        telemetry.addData("In scoring position", inPosition);
        telemetry.addData("Launcher", "%s, %.0f / %.0f ticks/s, %d shots left",
                launcher.stepName(), launcher.actualSpeed(), launcher.targetSpeed(),
                launcher.shotsLeft());
        telemetry.addData("Stage times", stageTimes);
        telemetry.update();
    }
}
