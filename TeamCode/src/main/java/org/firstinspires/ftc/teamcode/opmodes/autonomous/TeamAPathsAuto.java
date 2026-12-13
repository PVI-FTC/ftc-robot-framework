package org.firstinspires.ftc.teamcode.opmodes.autonomous;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import org.firstinspires.ftc.teamcode.common.autonomous.AutoSequence;
import org.firstinspires.ftc.teamcode.common.autonomous.WaitStep;
import org.firstinspires.ftc.teamcode.common.localization.PoseEstimate;
import org.firstinspires.ftc.teamcode.robots.teamA.TeamAPedroConfiguration;
import org.firstinspires.ftc.teamcode.robots.teamA.TeamAPedroFollowerFactory;
import org.firstinspires.ftc.teamcode.robots.teamA.TeamAPedroPathRoute;
import org.firstinspires.ftc.teamcode.robots.teamA.TeamAPedroPathStep;
import org.firstinspires.ftc.teamcode.robots.teamA.TeamAPedroRobot;
import org.firstinspires.ftc.teamcode.robots.teamA.TeamAPollenFeedStep;

@Autonomous(name = "Paths", group = "Team A")
public final class TeamAPathsAuto extends OpMode {
    private static final TeamAPedroPathRoute[] ROUTES = {
            TeamAPedroPathRoute.PATHS,
            TeamAPedroPathRoute.BIOBUZZ_SECOND_TEST_PATH,
            TeamAPedroPathRoute.BIOBUZZ_THIRD_TEST_PATH
    };

    private TeamAPedroRobot robot;
    private AutoSequence sequence;
    private int selectedIndex;
    private boolean previousUp;
    private boolean previousDown;

    @Override
    public void init() {
        robot = new TeamAPedroRobot(TeamAPedroConfiguration.pathsAutonomousConfiguration(),
                new TeamAPedroFollowerFactory());
        robot.initialize(hardwareMap);
        previousUp = gamepad1.dpad_up;
        previousDown = gamepad1.dpad_down;
        showSelection();
    }

    @Override
    public void init_loop() {
        boolean up = gamepad1.dpad_up;
        boolean down = gamepad1.dpad_down;
        if (up && !previousUp) {
            selectedIndex = (selectedIndex + ROUTES.length - 1) % ROUTES.length;
        } else if (down && !previousDown) {
            selectedIndex = (selectedIndex + 1) % ROUTES.length;
        }
        previousUp = up;
        previousDown = down;
        showSelection();
    }

    @Override
    public void start() {
        TeamAPedroPathRoute route = ROUTES[selectedIndex];
        robot.preparePath(route);
        TeamAPedroPathRoute exit = null;
        sequence = new AutoSequence();
        if (route == TeamAPedroPathRoute.BIOBUZZ_THIRD_TEST_PATH) {
            sequence.addStep(new WaitStep(6.0));
            exit = TeamAPedroPathRoute.BIOBUZZ_THIRD_TEST_EXIT;
        } else if (route == TeamAPedroPathRoute.BIOBUZZ_SECOND_TEST_PATH) {
            exit = TeamAPedroPathRoute.BIOBUZZ_SECOND_TEST_EXIT;
        }
        sequence.addStep(new TeamAPedroPathStep(robot, route));
        if (exit != null) {
            robot.startPollenLaunch(hardwareMap);
            sequence.addStep(new WaitStep(1.0));
            sequence.addStep(new TeamAPollenFeedStep(robot));
            sequence.addStep(new TeamAPedroPathStep(robot, exit));
        }
        sequence.start();
    }

    @Override
    public void loop() {
        if (!sequence.isFinished()) {
            robot.update();
            sequence.update();
            if (sequence.isFinished()) {
                robot.stop();
            }
        }
        telemetry.addData("Selected path", ROUTES[selectedIndex].getDisplayName());
        telemetry.addData("Status", sequence.isFinished() ? "Complete" : "Running");
        telemetry.addData("Step", sequence.getCurrentStepName());
        PoseEstimate pose = robot.getPoseEstimate();
        if (pose.isAvailable()) {
            telemetry.addData("Pose (in, deg)", "%.2f, %.2f, %.1f",
                    pose.getXInches(), pose.getYInches(), Math.toDegrees(pose.getHeadingRadians()));
        }
    }

    @Override
    public void stop() {
        if (sequence != null) sequence.stop();
        if (robot != null) robot.stop();
    }

    private void showSelection() {
        TeamAPedroPathRoute route = ROUTES[selectedIndex];
        telemetry.addData("Selected path", "%d/%d  %s",
                selectedIndex + 1, ROUTES.length, route.getDisplayName());
        telemetry.addLine("D-pad Up/Down selects a path. START runs it.");
        telemetry.addData("Start pose (in, deg)", "%.4f, %.4f, %.0f",
                route.getStartXInches(), route.getStartYInches(),
                Math.toDegrees(route.getStartHeadingRadians()));
    }
}
