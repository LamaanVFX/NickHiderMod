package org.polyfrost.nickhider.mixin;

import net.minecraft.client.gui.GameGui;
import org.polyfrost.nickhider.util.NameRewriter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Rewrites only the local player's nickname when Hypixel sends it in a HUD title/subtitle.
 *
 * Minecraft 1.8.9 stores title text in GameGui via displayTitle(String, String, int, int, int).
 * Other title content passes through unchanged, and this does not modify chat, tablist,
 * nametags, Mellow, or any persistent nickname state.
 */
@Mixin(GameGui.class)
public abstract class MixinGameGuiTitle {
    @ModifyVariable(
            method = "displayTitle(Ljava/lang/String;Ljava/lang/String;III)V",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 0
    )
    private String nickhider$rewriteTitle(String title) {
        return NameRewriter.rewriteLocalDisplayText(title);
    }

    @ModifyVariable(
            method = "displayTitle(Ljava/lang/String;Ljava/lang/String;III)V",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 1
    )
    private String nickhider$rewriteSubtitle(String subtitle) {
        return NameRewriter.rewriteLocalDisplayText(subtitle);
    }
}
