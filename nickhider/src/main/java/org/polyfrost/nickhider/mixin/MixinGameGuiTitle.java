package org.polyfrost.nickhider.mixin;

import net.minecraft.client.gui.GameGui;
import org.polyfrost.nickhider.util.NameRewriter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Rewrites the visible title and subtitle before the HUD renders them. */
@Mixin(GameGui.class)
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
