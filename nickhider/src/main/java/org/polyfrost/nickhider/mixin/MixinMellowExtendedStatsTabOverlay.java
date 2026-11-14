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
 * Mellow 7.1.3 builds each extended-tab cell in getColumnValue().
 * Column 2 is the Name column. The PlayerInfo profile whose UUID matches Minecraft.player.getUuid()
 * is Mellow's own local row; capture its server-side profile name as our disguise alias, then
 * replace it. Enemy rows (including Mellow-denicked rows) are untouched.
 */
@Pseudo
@Mixin(targets = "com.roxiun.mellow.feature.stats.tab.ExtendedStatsTabOverlay", remap = false)
public abstract class MixinMellowExtendedStatsTabOverlay {
    @Inject(
            method = "getColumnValue(Lnet/minecraft/unmapped/C_97147141;ILcom/roxiun/mellow/stats/StatScope;)Ljava/lang/String;",
            at = @At("RETURN"),
            cancellable = true,
            remap = false
    )
    private void nickhider$rewriteOwnMellowName(@Coerce Object playerInfoObject, int column,
                                                 @Coerce Object scope,
                                                 CallbackInfoReturnable<String> cir) {
        if (column != 2 || playerInfoObject == null) return;

        PlayerInfo playerInfo = (PlayerInfo) playerInfoObject;
        GameProfile profile = playerInfo.getProfile();
        if (!ClientAccess.observeLocalProfile(profile)) return;

        String original = cir.getReturnValue();
        String rewritten = NameRewriter.rewriteLocalDisplayText(original);
        if (rewritten != null && !rewritten.equals(original)) {
            cir.setReturnValue(rewritten);
        }
    }
}
