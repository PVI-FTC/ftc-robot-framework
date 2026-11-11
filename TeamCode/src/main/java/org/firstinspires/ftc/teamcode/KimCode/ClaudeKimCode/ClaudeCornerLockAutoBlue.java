package org.firstinspires.ftc.teamcode.KimCode.ClaudeKimCode;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;

/**
 * The Claude Corner Lock Auto for the Blue alliance. All of the behavior is in
 * {@link ClaudeCornerLockAuto}.
 */
@Autonomous(name = "Claude Corner Lock Blue", group = "KimCode")
public final class ClaudeCornerLockAutoBlue extends ClaudeCornerLockAuto {
    @Override
    protected HiveField.Alliance alliance() {
        return HiveField.Alliance.BLUE;
    }
}
