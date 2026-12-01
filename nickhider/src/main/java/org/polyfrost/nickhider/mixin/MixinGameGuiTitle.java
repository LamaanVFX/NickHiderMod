package org.polyfrost.nickhider.mixin;

import org.polyfrost.nickhider.util.NameRewriter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Pseudo;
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
// Match the working production JAR's intermediary target directly.
@Pseudo
@Mixin(targets = "net.minecraft.unmapped.C_97866173", remap = false)
public abstract class MixinGameGuiTitle {
    @Shadow(remap = false)
    private String f_53236833;

    @Shadow(remap = false)
    private String f_62781793;

    @Inject(method = "m_94668477(F)V", at = @At("HEAD"), remap = false)
    private void nickhider$rewriteVisibleTitles(float tickDelta, CallbackInfo ci) {
        this.f_53236833 = NameRewriter.rewriteLocalDisplayText(this.f_53236833);
        this.f_62781793 = NameRewriter.rewriteLocalDisplayText(this.f_62781793);
    }
}
