package org.polyfrost.nickhider.mixin;

import net.minecraft.client.render.TextRenderer;
import org.polyfrost.nickhider.util.NameRewriter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Rewrites at the shared immediate text draw entry point used by chat, tab, HUD and nametags. */
@Mixin(TextRenderer.class)
public abstract class MixinTextRenderer {
    @ModifyVariable(
            method = "drawLayer(Ljava/lang/String;FFIZ)I",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 0
    )
    private String nickhider$rewriteRenderedText(String text) {
        return NameRewriter.rewrite(text);
    }
}
