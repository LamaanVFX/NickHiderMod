package org.polyfrost.nickhider.mixin;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.gui.overlay.PlayerTabOverlay;
import org.polyfrost.nickhider.util.NameRewriter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Rewrites tab-list profile names at the point they are obtained for drawing. */
@Mixin(PlayerTabOverlay.class)
public abstract class MixinPlayerTabOverlay {
    @Redirect(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/authlib/GameProfile;getName()Ljava/lang/String;",
                    remap = false
            )
    )
    private String nickhider$rewriteTabName(GameProfile profile) {
        return NameRewriter.rewritePlayerName(profile.getName(), profile);
    }
}
