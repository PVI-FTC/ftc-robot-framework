package org.firstinspires.ftc.teamcode.robots.teamA;

import com.qualcomm.robotcore.util.ElapsedTime;
import org.firstinspires.ftc.teamcode.common.autonomous.AutoStep;

/** Feeds preloaded pollen continuously while the launcher is spun up. */
public final class TeamAPollenFeedStep implements AutoStep {
    private static final double FEED_SECONDS = 6.0;
    private final TeamAPedroRobot robot;
    private final ElapsedTime timer = new ElapsedTime();
    private boolean finished = true;

    public TeamAPollenFeedStep(TeamAPedroRobot robot) {
        this.robot = robot;
    }

    @Override public void start() {
        robot.startPollenFeed();
        finished = false;
        timer.reset();
    }

    @Override public void update() {
        if (!finished && timer.seconds() >= FEED_SECONDS) {
            finished = true;
        }
    }

    @Override public boolean isFinished() {
        return finished;
    }

    @Override public void stop() {
        robot.stopPollenShot();
        finished = true;
    }

    @Override public String getName() {
        return "Feed pollen";
    }
}
