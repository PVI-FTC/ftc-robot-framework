package org.firstinspires.ftc.teamcode.KimCode.ClaudeKimCode;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;

/**
 * The Claude Corner Lock Auto for the Red alliance. All of the behavior is in
 * {@link ClaudeCornerLockAuto}.
 */
@Autonomous(name = "Claude Corner Lock Red", group = "KimCode")
public final class ClaudeCornerLockAutoRed extends ClaudeCornerLockAuto {
    @Override
    protected HiveField.Alliance alliance() {
        return HiveField.Alliance.RED;
    }
}
