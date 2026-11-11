package org.firstinspires.ftc.teamcode.KimCode.ClaudeKimCode;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;

/** The Claude Hive Auto for the Blue alliance. All of the behavior is in {@link ClaudeHiveAuto}. */
@Autonomous(name = "Claude Hive Auto Blue", group = "KimCode")
public final class ClaudeHiveAutoBlue extends ClaudeHiveAuto {
    @Override
    protected HiveField.Alliance alliance() {
        return HiveField.Alliance.BLUE;
    }
}
