package org.polyfrost.nickhider.mixin;

import net.minecraft.client.gui.GameGui;
import org.polyfrost.nickhider.util.NameRewriter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Rewrites the two stored HUD title strings immediately before Minecraft draws them.
 *
 * This is intentionally performed at the HUD render boundary rather than relying on the
 * packet/setter path: Hypixel's duel victory subtitle is rendered from these stored fields.
 * Only local-account aliases are rewritten. Other title content remains unchanged.
 */
@Mixin(GameGui.class)
public abstract class MixinGameGuiTitle {
    @Shadow
    private String displayedTitle;

    @Shadow
    private String displayedSubTitle;

    @Inject(method = "render", at = @At("HEAD"))
    private void nickhider$rewriteVisibleTitles(float tickDelta, CallbackInfo ci) {
        this.displayedTitle = NameRewriter.rewriteLocalDisplayText(this.displayedTitle);
        this.displayedSubTitle = NameRewriter.rewriteLocalDisplayText(this.displayedSubTitle);
    }
}
