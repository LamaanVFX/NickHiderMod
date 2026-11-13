package org.polyfrost.nickhider.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.entity.Entity;
import org.polyfrost.nickhider.util.NameRewriter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Rewrites the string passed to the actual in-world name-tag renderer. */
@Mixin(EntityRenderer.class)
public abstract class MixinEntityRenderer {
    @ModifyVariable(
            method = "renderNameTag(Lnet/minecraft/entity/Entity;Ljava/lang/String;DDDI)V",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 0
    )
    private String nickhider$rewriteNameTag(String text, @Local(argsOnly = true) Entity entity) {
        return NameRewriter.rewriteEntityName(text, entity);
    }
}
