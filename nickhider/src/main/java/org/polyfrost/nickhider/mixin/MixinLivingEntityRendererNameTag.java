package org.polyfrost.nickhider.mixin;

import org.polyfrost.nickhider.util.NameRewriter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Rewrites the local display-name string at the final name-tag render path.
 * Mellow 7.1.3 also targets this exact RendererLivingEntity.renderName method for nametag
 * background styling, so this is the active in-world player-name path with Mellow installed.
 */
@Pseudo
@Mixin(targets = "net.minecraft.unmapped.C_71252617", remap = false)
public abstract class MixinLivingEntityRendererNameTag {
    @ModifyVariable(
            method = "m_57999929(Lnet/minecraft/unmapped/C_74425583;DDD)V",
            at = @At(value = "STORE", ordinal = 2),
            ordinal = 0,
            remap = false
    )
    private String nickhider$rewriteLivingNametag(String original) {
        return NameRewriter.rewriteDisplayText(original);
    }
}
