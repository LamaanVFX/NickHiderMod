package org.polyfrost.nickhider.mixin;

import net.minecraft.client.gui.GameGui;
import org.polyfrost.nickhider.util.NameRewriter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Rewrites the local player's nickname in the HUD title and subtitle immediately before
 * Minecraft renders them. Uses the mapped OneClient/Feather GameGui target and the real
 * title/subtitle fields; it does not alter the chat, tab, Mellow, or nametag pipelines.
 */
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
