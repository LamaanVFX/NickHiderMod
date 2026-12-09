package org.polyfrost.nickhider.mixin;

import net.minecraft.client.gui.GameGui;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.scoreboard.team.AbstractTeam;
import net.minecraft.scoreboard.team.Team;
import org.polyfrost.nickhider.util.NameRewriter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Rewrites the same formatted scoreboard strings used for width measurement and drawing.
 * The production 1.8.9 intermediary selectors are intentionally explicit.
 */
@Mixin(value = GameGui.class, remap = false)
public abstract class MixinGameGuiScoreboard {
    @Redirect(
            method = "m_68540463(Lnet/minecraft/unmapped/C_30593188;Lnet/minecraft/unmapped/C_43718703;)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/unmapped/C_97595263;m_12027240(Lnet/minecraft/unmapped/C_72624737;Ljava/lang/String;)Ljava/lang/String;",
                    remap = false),
            remap = false, require = 0)
    private String nickhider$rewriteScoreboardRow(AbstractTeam team, String name) {
        return NameRewriter.rewriteDisplayText(Team.getMemberDisplayName(team, name));
    }

    @Redirect(
            method = "m_68540463(Lnet/minecraft/unmapped/C_30593188;Lnet/minecraft/unmapped/C_43718703;)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/unmapped/C_30593188;m_42112106()Ljava/lang/String;",
                    remap = false),
            remap = false, require = 0)
    private String nickhider$rewriteScoreboardTitle(ScoreboardObjective objective) {
        return NameRewriter.rewriteDisplayText(objective.getDisplayName());
    }
}
