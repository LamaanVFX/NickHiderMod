package org.polyfrost.nickhider.mixin;

import net.minecraft.client.network.PlayerInfo;
import org.polyfrost.nickhider.util.NameRewriter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Mellow 7.x draws its extended tab list in ExtendedStatsTabOverlay instead of asking vanilla's
 * PlayerTabOverlay for the row string. Rewrite only the name column after Mellow has finished
 * applying its own nick/denick formatting.
 */
@Pseudo
@Mixin(targets = "com.roxiun.mellow.feature.stats.tab.ExtendedStatsTabOverlay", remap = false)
public abstract class MixinMellowExtendedStatsTabOverlay {
    @Inject(
            method = "getDisplayValue",
            at = @At("RETURN"),
            cancellable = true,
            remap = false
    )
    private void nickhider$rewriteMellowNameCell(PlayerInfo playerInfo, int column,
                                                  @Coerce Object scope, int displayColumnIndex,
                                                  CallbackInfoReturnable<String> cir) {
        // Mellow uses column id 2 for its player-name cell (including its optional head icon).
        if (column != 2) return;

        String original = cir.getReturnValue();
        String rewritten = NameRewriter.rewriteDisplayText(original);
        if (rewritten != original && (rewritten == null || !rewritten.equals(original))) {
            cir.setReturnValue(rewritten);
        }
    }
}
