package org.firstinspires.ftc.teamcode.KimCode.ClaudeKimCode;

import com.pedropathing.api.Paths;
import com.pedropathing.follower.Follower;
import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.teamcode.pedro.Constants;

/**
 * Claude Hive Auto: look at our HIVE to find the raised CELL, drive to that CELL's launch spot,
 * line up on it with the Limelight, fire the 4 preloaded balls, and park in the LOADING ZONE.
 *
 * <p>The robot starts against its own wall, beside its LOADING ZONE. It first drives to the
 * viewing spot in front of the HIVE, where the Limelight can see both CELLs, and works out which
 * one is raised. A CELL's opening points along the field's x axis, so the robot then drives
 * around the frame to stand level with the raised CELL at x = 52 (or -52) and face back toward
 * the center. There it lines up on the CELL's tags and fires. With no answer from vision, it
 * assumes the HIVE hasn't tipped, and if it can't see the tags at the launch spot either, it
 * fires at the speed worked out from its field position.</p>
 *
 * <p>The clock outranks every stage. If the robot has not parked by
 * {@link #EMERGENCY_RETURN_SECONDS}, it drops what it is doing and drives to the LOADING ZONE at
 * {@link #EMERGENCY_PATH_SPEED_FRACTION}. This also happens if it is already on a normal return
 * at that time: that return is restarted at the faster speed, because at the normal speed it
 * might not arrive in time. At {@link #HARD_STOP_SECONDS} the robot stops wherever it is, so it
 * is still when AUTO ends.</p>
 *
 * <p>{@link ClaudeHiveAutoRed} and {@link ClaudeHiveAutoBlue} only choose the alliance. Each pass
 * through {@link #loop()} checks the clock, runs the current stage for a moment, and updates the
 * follower once. Nothing waits or sleeps. Like {@link HiveAuto}, this OpMode owns its follower
 * directly; see "KimCode Hive Auto exception" in ARCHITECTURE.md.</p>
 */
public abstract class ClaudeHiveAuto extends OpMode {
    private enum Stage {
        DRIVE_TO_VIEW, LOOK, DRIVE_TO_SPOT, AIM, LAUNCH, RETURN, EMERGENCY_RETURN, DONE
    }

    private static final int PRELOADED_BALLS = 4;

    /**
     * PLACEHOLDER, tune on the real robot: seconds after START. If the robot has not parked by
     * now, it goes there at {@link #EMERGENCY_PATH_SPEED_FRACTION}.
     */
    private static final double EMERGENCY_RETURN_SECONDS = 26.0;
    /** PLACEHOLDER, tune on the real robot: share of top speed for the emergency return. */
    private static final double EMERGENCY_PATH_SPEED_FRACTION = 1.0;
    /**
     * PLACEHOLDER, tune on the real robot: seconds after START. The robot stops here even if it
     * hasn't arrived, so it is motionless when AUTO ends at 30 s.
     */
    private static final double HARD_STOP_SECONDS = 29.5;
    /** PLACEHOLDER: share of top speed for normal paths. Kept low for first runs. */
    private static final double PATH_SPEED_FRACTION = 0.30;
    /** PLACEHOLDER: how long the robot looks at the HIVE from the viewing spot. */
    private static final double LOOK_TIME_LIMIT_SECONDS = 2.0;
    /**
     * PLACEHOLDER: how long the robot waits at the launch spot to see any of the CELL's tags.
     * With none seen by then, it fires at the speed worked out from its field position.
     */
    private static final double FIND_TAGS_TIME_LIMIT_SECONDS = 1.0;
    /** PLACEHOLDER: how long the robot may spend lining up on the tags before firing anyway. */
    private static final double AIM_TIME_LIMIT_SECONDS = 2.0;
    /** PLACEHOLDER: how close to the CELL's center the robot must point before firing. */
    private static final double AIM_TOLERANCE_DEGREES = 2.0;
    /** Gives each turn time to finish, and the camera time to see it, before the next one. */
    private static final double AIM_CORRECTION_SECONDS = 0.25;

    private final ElapsedTime matchTimer = new ElapsedTime();
    private final ElapsedTime stageTimer = new ElapsedTime();
    private final ElapsedTime aimTimer = new ElapsedTime();
    /** When each stage began, for timing a run. */
    private final StringBuilder stageTimes = new StringBuilder();
    private Follower follower;
    private KimHiveVision vision;
    private KimLauncher launcher;
    private Stage stage = Stage.DRIVE_TO_VIEW;

    /** The points the robot is driving through, one straight path to each. */
    private Pose[] route = new Pose[0];
    private int routeIndex;
    private double routeSpeedFraction = PATH_SPEED_FRACTION;

    /** If vision never gives an answer, the robot assumes the HIVE hasn't tipped. */
    private boolean targetIsStartRaisedCell = true;
    /** True once the camera has seen the target CELL's tags at the launch spot. */
    private boolean usingVision;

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
        telemetry.addData("Claude Hive Auto", "%s, ready", alliance());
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
        enterStage(Stage.DRIVE_TO_VIEW);
        // The follower only learns the new pose on its next update, so name the start here.
        startRoute(startPose(), PATH_SPEED_FRACTION,
                fieldPose(HiveField.VIEW_X_INCHES, HiveField.VIEW_Y_INCHES));
    }

    @Override
    public void loop() {
        checkClock();
        runStage();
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

    /** The clock outranks every stage: this is what makes sure the robot parks in time. */
    private void checkClock() {
        double seconds = matchTimer.seconds();
        if (stage == Stage.DONE) {
            return;
        }
        if (seconds >= HARD_STOP_SECONDS) {
            enterDone();
        } else if (seconds >= EMERGENCY_RETURN_SECONDS && stage != Stage.EMERGENCY_RETURN) {
            // A normal return that is still going at this time is too slow to trust, so it
            // speeds up too.
            enterReturn(Stage.EMERGENCY_RETURN, EMERGENCY_PATH_SPEED_FRACTION);
        }
    }

    private void runStage() {
        switch (stage) {
            case DRIVE_TO_VIEW:
                if (isRouteFinished()) {
                    enterStage(Stage.LOOK);
                }
                break;
            case LOOK:
                runLook();
                break;
            case DRIVE_TO_SPOT:
                if (isRouteFinished()) {
                    enterStage(Stage.AIM);
                    aimTimer.reset();
                }
                break;
            case AIM:
                runAim();
                break;
            case LAUNCH:
                if (launcher.isDoneFiring()) {
                    enterReturn(Stage.RETURN, PATH_SPEED_FRACTION);
                }
                break;
            case RETURN:
            case EMERGENCY_RETURN:
                if (isRouteFinished()) {
                    enterDone();
                }
                break;
            case DONE:
            default:
                break;
        }
    }

    /** At the viewing spot: works out which CELL is raised, or gives up at the time limit. */
    private void runLook() {
        vision.update(follower.pose());
        HiveCellFinder.Answer answer = vision.finder().answer();
        if (answer != HiveCellFinder.Answer.NOT_SURE
                || !vision.isAvailable()
                || stageTimer.seconds() >= LOOK_TIME_LIMIT_SECONDS) {
            targetIsStartRaisedCell = answer != HiveCellFinder.Answer.TIPPED;
            enterDriveToSpot();
        }
    }

    /**
     * At the launch spot: lines up on the target CELL and sets the launcher speed from what the
     * camera sees. With no tags seen in time, it fires at the speed from its field position.
     */
    private void runAim() {
        Pose pose = follower.pose();
        vision.update(pose);
        KimHiveVision.CellView target = targetIsStartRaisedCell
                ? vision.startRaisedCell() : vision.startLoweredCell();

        if (target.isVisible()) {
            usingVision = true;
            setSpeedFromTags(target);
        }
        if (!usingVision && stageTimer.seconds() >= FIND_TAGS_TIME_LIMIT_SECONDS) {
            enterLaunch();
            return;
        }
        // The four tags span 13 inches, so only all of them together show the CELL's center.
        boolean allTagsSeen = target.tagCount() == KimHiveVision.TAGS_PER_CELL;
        boolean aimed = allTagsSeen
                && Math.abs(target.targetXDegrees()) <= AIM_TOLERANCE_DEGREES;

        if (aimed || stageTimer.seconds() >= AIM_TIME_LIMIT_SECONDS) {
            enterLaunch();
        } else if (allTagsSeen && aimTimer.seconds() >= AIM_CORRECTION_SECONDS) {
            aimTimer.reset();
            // A tag to the right has a positive angle, and turning right lowers the heading.
            follower.hold(pose.withHeading(
                    pose.heading() - Math.toRadians(target.targetXDegrees())));
        }
    }

    private void setSpeedFromTags(KimHiveVision.CellView target) {
        double cameraDistance = HiveCellFinder.distanceToRaisedTagInches(target.targetYDegrees());
        if (!Double.isNaN(cameraDistance)) {
            launcher.spinUpTo(HiveShotTable.speedForDistance(
                    cameraDistance + HiveField.CAMERA_FORWARD_INCHES));
        }
    }

    /** Spins up during the drive, so the wheel is ready as soon as the robot arrives. */
    private void enterDriveToSpot() {
        enterStage(Stage.DRIVE_TO_SPOT);
        Pose spot = launchSpot();
        launcher.spinUpTo(HiveShotTable.speedForDistance(HiveField.distanceToCellInches(
                alliance(), targetIsStartRaisedCell, spot.x(), spot.y())));
        // Finishes turning on the first leg, so the last leg is straight at the CELL's opening.
        double heading = HiveField.launchHeadingDegrees(targetIsStartRaisedCell);
        startRoute(follower.pose(), PATH_SPEED_FRACTION,
                clearOfFrameSpot(targetIsStartRaisedCell, heading), spot);
    }

    private void enterLaunch() {
        enterStage(Stage.LAUNCH);
        launcher.fire(PRELOADED_BALLS);
    }

    /**
     * Drives to the LOADING ZONE. A robot between the HIVE frame and the wall goes straight
     * there. A robot beside the HIVE first goes to the frame-clear spot on its side, so it
     * misses the frame's feet.
     */
    private void enterReturn(Stage returnStage, double speedFraction) {
        enterStage(returnStage);
        launcher.stop();
        Pose pose = follower.pose();
        Pose park = fieldPose(HiveField.PARK_X_INCHES, HiveField.PARK_Y_INCHES);
        if (redFrameY(pose) > HiveField.CLEAR_OF_FRAME_Y_INCHES) {
            boolean onStartRaisedSide = redFrameX(pose) >= 0.0;
            startRoute(pose, speedFraction,
                    clearOfFrameSpot(onStartRaisedSide, HiveField.FACING_HIVE_DEGREES), park);
        } else {
            startRoute(pose, speedFraction, park);
        }
    }

    private void enterDone() {
        enterStage(Stage.DONE);
        launcher.stop();
        follower.stop();
    }

    private void enterStage(Stage newStage) {
        stage = newStage;
        stageTimer.reset();
        stageTimes.append(String.format("%s %.1f  ", newStage, matchTimer.seconds()));
    }

    /** Starts driving through these points, one straight path to each, starting at from. */
    private void startRoute(Pose from, double speedFraction, Pose... points) {
        route = points;
        routeIndex = 0;
        routeSpeedFraction = speedFraction;
        drive(from, route[0]);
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
                .with(Constants.foresightConfig.maxPathSpeed.at(routeSpeedFraction));
        follower.follow(path);
    }

    private Pose startPose() {
        return fieldPose(HiveField.START_X_INCHES, HiveField.START_Y_INCHES);
    }

    private Pose launchSpot() {
        return HiveField.pose(alliance(), HiveField.launchXInches(targetIsStartRaisedCell),
                HiveField.CELL_Y_INCHES, HiveField.launchHeadingDegrees(targetIsStartRaisedCell));
    }

    private Pose clearOfFrameSpot(boolean startRaisedSide, double headingDegrees) {
        return HiveField.pose(alliance(), HiveField.clearOfFrameXInches(startRaisedSide),
                HiveField.CLEAR_OF_FRAME_Y_INCHES, headingDegrees);
    }

    private Pose fieldPose(double xInches, double yInches) {
        return HiveField.pose(alliance(), xInches, yInches, HiveField.FACING_HIVE_DEGREES);
    }

    /** The robot's x as it would be written for Red. Blue's field is Red's turned 180 degrees. */
    private double redFrameX(Pose pose) {
        return alliance() == HiveField.Alliance.BLUE ? -pose.x() : pose.x();
    }

    /** The robot's y as it would be written for Red. */
    private double redFrameY(Pose pose) {
        return alliance() == HiveField.Alliance.BLUE ? -pose.y() : pose.y();
    }

    private void publishTelemetry() {
        Pose pose = follower.pose();
        telemetry.addData("Alliance", alliance());
        telemetry.addData("Stage", stage);
        telemetry.addData("Time", "%.1f s", matchTimer.seconds());
        telemetry.addData("Pose", "(%.1f, %.1f, %.0f deg)", pose.x(), pose.y(),
                Math.toDegrees(pose.heading()));
        telemetry.addData("Raised CELL", vision.finder().answer());
        telemetry.addData("Shot", "%s, %s", usingVision ? "using vision" : "field position",
                targetIsStartRaisedCell ? "start-raised CELL" : "start-lowered CELL");
        telemetry.addData("Launcher", "%s, %.0f / %.0f ticks/s, %d shots left",
                launcher.stepName(), launcher.actualSpeed(), launcher.targetSpeed(),
                launcher.shotsLeft());
        telemetry.addData("Stage times", stageTimes);
        telemetry.update();
    }
}
