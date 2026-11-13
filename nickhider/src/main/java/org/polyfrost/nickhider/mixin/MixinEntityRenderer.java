package org.polyfrost.nickhider.mixin;

import net.minecraft.client.render.entity.EntityRenderer;
import org.polyfrost.nickhider.util.NameRewriter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Rewrites the final string passed to the in-world name-tag renderer. */
@Mixin(EntityRenderer.class)
public abstract class MixinEntityRenderer {
    @ModifyVariable(
            method = "renderNameTag(Lnet/minecraft/entity/Entity;Ljava/lang/String;DDDI)V",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 0
    )
    private String nickhider$rewriteNameTag(String text) {
        return NameRewriter.rewriteDisplayText(text);
    }
}
