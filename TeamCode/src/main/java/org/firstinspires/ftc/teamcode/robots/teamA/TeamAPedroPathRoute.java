package org.firstinspires.ftc.teamcode.robots.teamA;

import com.pedropathing.follower.Follower;
import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;

/** Team A paths that can be selected from the Pedro autonomous menu. */
public enum TeamAPedroPathRoute {
    LP11_PILOT("LP-11 Pilot (24 in)", 0.0, 0.0, 0.0, 24.0, 0.0, 0.0),
    DECODE_ROUTE("DECODE Route", 56.0, 8.0, 90.0, 48.0, 81.0, 135.0),
    CURVING_TEST("Curving Test", 56.0, 8.0, 90.0, 24.30746863099743, 93.82603876301096, 179.84797452163),
    ILLEGAL_PATH("Illegal Path", 56.0, 8.0, 90.0, 103.42511867493754, 32.68189726856656, 90.0),
    PATHS("Paths", 55.8068, 8.3863, 90.0, 15.5541, 106.8829, 180.0),
    BIOBUZZ_SECOND_TEST_PATH("BIOBUZZ_Second_Test_Path",
            55.8068, 8.3863, 90.0, 22.1945, 13.3986, 49.0),
    BIOBUZZ_SECOND_TEST_EXIT("BIOBUZZ exit",
            22.1945, 13.3986, 49.0, 13.8156, 92.0085, 90.0),
    BIOBUZZ_THIRD_TEST_PATH("BIOBUZZ_Third_Test_Path",
            61.5, 132.0, 270.0, 23.0, 128.0, 315.0),
    BIOBUZZ_THIRD_TEST_EXIT("BIOBUZZ third test exit",
            23.0, 128.0, 315.0, 15.0, 120.0, 270.0);

    private final String displayName;
    private final double startXInches, startYInches, startHeadingDegrees;
    private final double endXInches, endYInches, endHeadingDegrees;

    TeamAPedroPathRoute(String displayName, double startXInches, double startYInches,
            double startHeadingDegrees, double endXInches, double endYInches,
            double endHeadingDegrees) {
        this.displayName = displayName;
        this.startXInches = startXInches;
        this.startYInches = startYInches;
        this.startHeadingDegrees = startHeadingDegrees;
        this.endXInches = endXInches;
        this.endYInches = endYInches;
        this.endHeadingDegrees = endHeadingDegrees;
    }

    public String getDisplayName() { return displayName; }
    public double getStartXInches() { return startXInches; }
    public double getStartYInches() { return startYInches; }
    public double getStartHeadingRadians() { return Math.toRadians(startHeadingDegrees); }
    public double getEndXInches() { return endXInches; }
    public double getEndYInches() { return endYInches; }
    public double getEndHeadingRadians() { return Math.toRadians(endHeadingDegrees); }

    Pose createStartPose() {
        return new Pose(startXInches, startYInches, getStartHeadingRadians());
    }

    Path build(Follower follower) {
        switch (this) {
            case PATHS: return TeamAPaths.build(this);
            case BIOBUZZ_SECOND_TEST_PATH: return TeamAPaths.buildBiobuzzCurve(this, 45.3772, 47.7546);
            case BIOBUZZ_SECOND_TEST_EXIT: return TeamAPaths.buildBiobuzzCurve(this, 26.3827, 90.1514);
            case BIOBUZZ_THIRD_TEST_PATH:
                return TeamAPaths.buildBiobuzzCurve(this, 44.60448856692933, 90.44606918392014);
            case BIOBUZZ_THIRD_TEST_EXIT:
                return TeamAPaths.buildBiobuzzCurve(this, 23.48509163942292, 129.5589555538296);
            case LP11_PILOT: return TeamAPedroPilotPath.build(follower);
            case DECODE_ROUTE: return TeamAPedroDecodePath.build(follower);
            case CURVING_TEST: return TeamAPedroCurvingTestPath.build(follower);
            case ILLEGAL_PATH: return TeamAPedroIllegalPath.build(follower);
            default: throw new IllegalStateException("No Team A Pedro path builder exists for " + this);
        }
    }
}
