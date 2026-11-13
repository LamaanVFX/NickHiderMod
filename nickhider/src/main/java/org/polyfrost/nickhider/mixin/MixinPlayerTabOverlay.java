package org.polyfrost.nickhider.mixin;

import net.minecraft.client.gui.overlay.PlayerTabOverlay;
import net.minecraft.client.network.PlayerInfo;
import org.polyfrost.nickhider.util.NameRewriter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Rewrites the final display string returned for a tab row. In the 1.8.9 Feather mappings the
 * row helper is named getDisplayName(PlayerInfo); it includes the server team/rank formatting.
 */
@Mixin(PlayerTabOverlay.class)
public abstract class MixinPlayerTabOverlay {
    @Invoker("getDisplayName")
    protected abstract String nickhider$invokeGetDisplayName(PlayerInfo info);

    @Redirect(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/overlay/PlayerTabOverlay;getDisplayName(Lnet/minecraft/client/network/PlayerInfo;)Ljava/lang/String;"
            )
    )
    private String nickhider$rewriteTabRow(PlayerTabOverlay overlay, PlayerInfo info) {
        String original = ((MixinPlayerTabOverlay) (Object) overlay).nickhider$invokeGetDisplayName(info);
        return NameRewriter.rewriteDisplayText(original);
    }
}
