package org.polyfrost.nickhider.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.entity.Entity;
import org.polyfrost.nickhider.util.NametagRewriteContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Coerce;

/**
 * In 1.8.9, player labels are rendered through RendererLivingEntity's renderName method, not
 * exclusively through EntityRenderer.renderNameTag. This is the exact method Mellow 7.1.3 wraps
 * for its nametag background support.
 */
@Pseudo
@Mixin(targets = "net.minecraft.unmapped.C_71252617", remap = false)
public abstract class MixinLivingEntityRendererNameTag {
    @WrapMethod(
            method = "m_57999929(Lnet/minecraft/unmapped/C_74425583;DDD)V",
            remap = false
    )
    private void nickhider$withNametagEntityContext(@Coerce Object renderedEntity,
                                                    double x, double y, double z,
                                                    Operation<Void> original) {
        Entity entity = (Entity) renderedEntity;
        Entity previous = NametagRewriteContext.enter(entity);
        try {
            original.call(renderedEntity, x, y, z);
        } finally {
            NametagRewriteContext.restore(previous);
        }
    }
}
