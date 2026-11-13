package org.polyfrost.nickhider.mixin;

import net.minecraft.client.render.TextRenderer;
import org.polyfrost.nickhider.util.NameRewriter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * OneClient/Argentum uses both TextRenderer.drawLayer overloads: the immediate path and the
 * batched text path. Hooking only the immediate path leaves batched chat/HUD text unchanged.
 */
@Mixin(TextRenderer.class)
public abstract class MixinTextRenderer {
    @ModifyVariable(
            method = "drawLayer(Ljava/lang/String;FFIZ)I",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 0
    )
    private String nickhider$rewriteImmediateText(String text) {
        return NameRewriter.rewrite(text);
    }

    @ModifyVariable(
            method = "drawLayer(Ljava/lang/String;Z)V",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 0
    )
    private String nickhider$rewriteBatchedText(String text) {
        return NameRewriter.rewrite(text);
    }
}
