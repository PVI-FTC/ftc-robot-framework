package org.firstinspires.ftc.teamcode.KimCode.ClaudeKimCode;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;

/** The Claude Hive Auto for the Red alliance. All of the behavior is in {@link ClaudeHiveAuto}. */
@Autonomous(name = "Claude Hive Auto Red", group = "KimCode")
public final class ClaudeHiveAutoRed extends ClaudeHiveAuto {
    @Override
    protected HiveField.Alliance alliance() {
        return HiveField.Alliance.RED;
    }
}
