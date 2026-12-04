package org.firstinspires.ftc.teamcode.robots.teamA;

import com.qualcomm.robotcore.util.ElapsedTime;
import org.firstinspires.ftc.teamcode.common.autonomous.AutoStep;

/** Feeds preloaded pollen in two bursts while keeping the launcher spun up. */
public final class TeamAPollenFeedStep implements AutoStep {
    private enum Phase {
        FIRST_BURST, PAUSE, SECOND_BURST, DONE
    }

    private static final double FIRST_BURST_SECONDS = 2.0;
    private static final double PAUSE_SECONDS = 4.0;
    private static final double SECOND_BURST_SECONDS = 4.0;
    private final TeamAPedroRobot robot;
    private final ElapsedTime timer = new ElapsedTime();
    private Phase phase = Phase.DONE;

    public TeamAPollenFeedStep(TeamAPedroRobot robot) {
        this.robot = robot;
    }

    @Override public void start() {
        robot.startPollenFeed();
        phase = Phase.FIRST_BURST;
        timer.reset();
    }

    @Override public void update() {
        switch (phase) {
            case FIRST_BURST:
                if (timer.seconds() >= FIRST_BURST_SECONDS) {
                    robot.stopPollenFeed();
                    phase = Phase.PAUSE;
                    timer.reset();
                }
                break;
            case PAUSE:
                if (timer.seconds() >= PAUSE_SECONDS) {
                    robot.startPollenFeed();
                    phase = Phase.SECOND_BURST;
                    timer.reset();
                }
                break;
            case SECOND_BURST:
                if (timer.seconds() >= SECOND_BURST_SECONDS) {
                    phase = Phase.DONE;
                }
                break;
            case DONE:
                break;
        }
    }

    @Override public boolean isFinished() {
        return phase == Phase.DONE;
    }

    @Override public void stop() {
        robot.stopPollenShot();
        phase = Phase.DONE;
    }

    @Override public String getName() {
        return phase == Phase.PAUSE ? "Pollen feed pause" : "Feed pollen";
    }
}
