package org.firstinspires.ftc.teamcode.robots.teamA;

import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.PIDFCoefficients;

/** Stationary diagnostic composition that owns only the two pollen shooting motors. */
public final class TeamAPollenTuningRobot {
    private final TeamAMechanismHardware hardware = new TeamAMechanismHardware();
    private final TeamAOuttakeSubsystem outtake = new TeamAOuttakeSubsystem(hardware);
    private PIDFCoefficients baseline;
    private boolean gainsChanged;

    public void initialize(HardwareMap hardwareMap) {
        hardware.initializePollenHardware(hardwareMap);
        outtake.initialize();
        baseline = outtake.getPollenGains();
    }

    public double getLaunchTarget() {
        return TeamAOuttakeSubsystem.POLLEN_LAUNCH_VELOCITY_TICKS_PER_SECOND;
    }

    public double getVelocity() {
        return outtake.getPollenVelocity();
    }

    public PIDFCoefficients getBaseline() {
        return new PIDFCoefficients(baseline.p, baseline.i, baseline.d, baseline.f,
                baseline.algorithm);
    }

    public void applyGains(PIDFCoefficients gains) {
        gainsChanged = true;
        outtake.setPollenGains(gains);
    }

    public void update(boolean spin, boolean feed) {
        if (spin) {
            outtake.requestPollenLaunch();
        } else {
            outtake.requestPollenOff();
        }
        outtake.update();
        outtake.setPollenFeedActive(spin && feed);
    }

    public void stop() {
        outtake.stopAutonomousPollenShot();
        if (gainsChanged) {
            outtake.setPollenGains(baseline);
            gainsChanged = false;
        }
    }
}
