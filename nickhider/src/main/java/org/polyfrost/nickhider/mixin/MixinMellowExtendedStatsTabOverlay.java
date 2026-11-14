package org.polyfrost.nickhider.mixin;

import com.mojang.authlib.GameProfile;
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
 * Nick Hider intentionally touches only the local player's name column. Enemy rows are returned
 * unchanged so Mellow's denicked usernames stay visible.
 */
@Pseudo
@Mixin(targets = "com.roxiun.mellow.feature.stats.tab.ExtendedStatsTabOverlay", remap = false)
public abstract class MixinMellowExtendedStatsTabOverlay {
    @Inject(
            method = "getDisplayValue(Lnet/minecraft/unmapped/C_97147141;ILcom/roxiun/mellow/stats/StatScope;I)Ljava/lang/String;",
            at = @At("RETURN"),
            cancellable = true,
            remap = false
    )
    private void nickhider$rewriteMellowNameCell(@Coerce Object playerInfoObject, int column,
                                                  @Coerce Object scope, int displayColumnIndex,
                                                  CallbackInfoReturnable<String> cir) {
        if (column != 2 || playerInfoObject == null) return;

        PlayerInfo playerInfo = (PlayerInfo) playerInfoObject;
        GameProfile profile = playerInfo.getProfile();
        if (!ClientAccess.isLocal(profile)) return;

        String original = cir.getReturnValue();
        String rewritten = NameRewriter.rewriteDisplayText(original);
        if (rewritten != null && !rewritten.equals(original)) {
            cir.setReturnValue(rewritten);
        }
    }
}
