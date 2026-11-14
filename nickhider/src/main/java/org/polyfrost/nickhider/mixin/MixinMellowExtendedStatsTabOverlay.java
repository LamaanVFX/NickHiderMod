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
 * Mellow 7.1.3 builds its extended tab cells through ExtendedStatsTabOverlay.getDisplayValue.
 * Only the authenticated local player's row is rewritten. Enemy rows are returned untouched,
 * preserving Mellow's own denicked usernames.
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
    private void nickhider$rewriteMellowLocalRow(@Coerce Object playerInfoObject, int column,
                                                  @Coerce Object scope, int displayColumnIndex,
                                                  CallbackInfoReturnable<String> cir) {
        if (playerInfoObject == null) return;

        PlayerInfo playerInfo = (PlayerInfo) playerInfoObject;
        GameProfile profile = playerInfo.getProfile();
        if (!ClientAccess.isLocal(profile)) return;

        // No column-index assumption: only the actual session IGN can match this replacement.
        String original = cir.getReturnValue();
        String rewritten = NameRewriter.rewriteLocalDisplayText(original);
        if (rewritten != null && !rewritten.equals(original)) {
            cir.setReturnValue(rewritten);
        }
    }
}
