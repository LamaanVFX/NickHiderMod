package org.polyfrost.nickhider.mixin;

import net.minecraft.client.gui.overlay.PlayerTabOverlay;
import net.minecraft.client.network.PlayerInfo;
import org.polyfrost.nickhider.util.NameRewriter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Rewrites the final row name returned by the vanilla tab overlay. Redirecting this call rather
 * than GameProfile.getName() preserves the server's team formatting, rank prefix and suffix.
 */
@Mixin(PlayerTabOverlay.class)
public abstract class MixinPlayerTabOverlay {
    @Invoker("getPlayerName")
    protected abstract String nickhider$invokeGetPlayerName(PlayerInfo info);

    @Redirect(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/overlay/PlayerTabOverlay;getPlayerName(Lnet/minecraft/client/network/PlayerInfo;)Ljava/lang/String;"
            )
    )
    private String nickhider$rewriteTabRow(PlayerTabOverlay overlay, PlayerInfo info) {
        String original = ((MixinPlayerTabOverlay) (Object) overlay).nickhider$invokeGetPlayerName(info);
        return NameRewriter.rewriteDisplayText(original);
    }
}
