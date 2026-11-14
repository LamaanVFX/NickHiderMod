package org.polyfrost.nickhider.mixin;

import net.minecraft.client.render.TextRenderer;
import org.polyfrost.nickhider.util.NameRewriter;
import org.polyfrost.nickhider.util.NametagRewriteContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * The vanilla 1.8.9 living nametag renderer eventually sends its prepared label through
 * TextRenderer. The ThreadLocal check makes this a no-op for every other string in the game.
 */
@Mixin(TextRenderer.class)
public abstract class MixinTextRenderer {
    @ModifyVariable(
            method = {
                    "drawWithShadow(Ljava/lang/String;FFI)I",
                    "draw(Ljava/lang/String;FFIZ)I",
                    "draw(Ljava/lang/String;III)I",
                    "drawTrimmed(Ljava/lang/String;IIII)V"
            },
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 0
    )
    private String nickhider$rewriteLocalNametag(String text) {
        if (!NametagRewriteContext.isLocalPlayer()) return text;
        return NameRewriter.rewriteDisplayText(text);
    }
}
