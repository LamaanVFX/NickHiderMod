package org.polyfrost.nickhider.mixin;

import net.minecraft.unmapped.C_97866173;
import org.polyfrost.nickhider.util.NameRewriter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Restores the original title and subtitle nick rewrite hook.
 *
 * The attached working Nick Hider JAR targets the game GUI title renderer and rewrites
 * both visible strings before they are rendered. Keep this separate from the generic
 * chat/tab/nametag pipeline because these are HUD-owned title fields.
 */
@Mixin(C_97866173.class)
public abstract class MixinGameGuiTitle {
    @Shadow
    private String title;

    @Shadow
    private String subtitle;

    @Inject(method = "render", at = @At("HEAD"))
    private void nickhider$rewriteVisibleTitles(float tickDelta, CallbackInfo ci) {
        this.title = NameRewriter.rewriteLocalDisplayText(this.title);
        this.subtitle = NameRewriter.rewriteLocalDisplayText(this.subtitle);
    }
}
