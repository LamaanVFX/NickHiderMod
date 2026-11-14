package org.polyfrost.nickhider.mixin;

import net.minecraft.entity.Entity;
import org.polyfrost.nickhider.util.NametagRewriteContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Marks the entity during the exact RendererLivingEntity.renderName method used by 1.8.9.
 * HEAD/RETURN injections coexist with Mellow's WrapMethod without competing for the wrapper.
 */
@Pseudo
@Mixin(targets = "net.minecraft.unmapped.C_71252617", remap = false)
public abstract class MixinLivingEntityRendererNameTag {
    @Inject(
            method = "m_57999929(Lnet/minecraft/unmapped/C_74425583;DDD)V",
            at = @At("HEAD"),
            remap = false
    )
    private void nickhider$beginNametag(@Coerce Object renderedEntity,
                                        double x, double y, double z,
                                        CallbackInfo ci) {
        NametagRewriteContext.enter((Entity) renderedEntity);
    }

    @Inject(
            method = "m_57999929(Lnet/minecraft/unmapped/C_74425583;DDD)V",
            at = @At("RETURN"),
            remap = false
    )
    private void nickhider$endNametag(@Coerce Object renderedEntity,
                                      double x, double y, double z,
                                      CallbackInfo ci) {
        NametagRewriteContext.exit();
    }
}
