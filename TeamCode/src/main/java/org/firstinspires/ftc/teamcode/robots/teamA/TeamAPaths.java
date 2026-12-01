package org.firstinspires.ftc.teamcode.robots.teamA;

import com.pedropathing.api.Paths;
import com.pedropathing.api.PoseFactory;
import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;
import org.firstinspires.ftc.teamcode.pedro.Constants;

/** The exported two-curve routes for the Paths autonomous. */
final class TeamAPaths {
    private static final PoseFactory DEGREES = PoseFactory.degrees();

    private TeamAPaths() {}

    static Path build(TeamAPedroPathRoute route) {
        return buildTwoCurves(route, DEGREES.of(116.4635, 94.1454, 180),
                DEGREES.of(134.4921, 29.2758, 0), DEGREES.of(88.1984, 135.9337, 0), 0.80);
    }

    static Path buildBiobuzzSecondTest(TeamAPedroPathRoute route) {
        return buildTwoCurves(route, DEGREES.of(22.1945, 13.3986, 49),
                DEGREES.of(45.3772, 47.7546, 0), DEGREES.of(26.3827, 90.1514, 0), 1.0);
    }

    private static Path buildTwoCurves(TeamAPedroPathRoute route, Pose join,
            Pose firstControl, Pose secondControl, double speedFraction) {
        Pose start = route.createStartPose();
        Pose end = new Pose(route.getEndXInches(), route.getEndYInches(),
                route.getEndHeadingRadians());

        Path first = Paths.curve(start, firstControl, join).linear(start, join);
        Path second = Paths.curve(join, secondControl, end).linear(join, end);
        return Paths.path(first, second)
                .with(Constants.foresightConfig.maxPathSpeed.at(speedFraction));
    }
}
