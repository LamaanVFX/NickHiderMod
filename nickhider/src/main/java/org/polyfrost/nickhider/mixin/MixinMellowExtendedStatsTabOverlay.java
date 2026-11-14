package org.polyfrost.nickhider.mixin;

import net.minecraft.client.network.PlayerInfo;
import org.polyfrost.nickhider.util.ClientAccess;
import org.polyfrost.nickhider.util.NameRewriter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Mellow 7.x draws its extended tab list in ExtendedStatsTabOverlay instead of asking vanilla's
 * PlayerTabOverlay for the row string.
 *
 * Nick Hider intentionally touches only the local player's row. Enemy names are left entirely
 * to Mellow, so its denicked real usernames remain visible and are never replaced by our custom
 * name, even when Hide Other Names is enabled.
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
        if (column != 2 || playerInfo == null || playerInfo.getProfile() == null) return;

        // Never alter an enemy's Mellow-resolved display name; only hide our own row.
        if (!ClientAccess.isLocal(playerInfo.getProfile().getId())) return;

        String original = cir.getReturnValue();
        String rewritten = NameRewriter.rewriteDisplayText(original);
        if (rewritten != null && !rewritten.equals(original)) {
            cir.setReturnValue(rewritten);
        }
    }
}
