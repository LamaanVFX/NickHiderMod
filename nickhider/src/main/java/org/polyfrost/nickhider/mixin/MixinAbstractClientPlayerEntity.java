package org.polyfrost.nickhider.mixin;

import net.minecraft.client.entity.living.player.ClientPlayerEntity;
import net.minecraft.resource.Identifier;
import org.polyfrost.nickhider.util.SkinPolicy;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Applies the session-aware skin policy to the local and remote player entity skin getter. */
@Mixin(ClientPlayerEntity.class)
public abstract class MixinAbstractClientPlayerEntity {
    @Inject(
            method = "getSkinTextureLocation()Lnet/minecraft/resource/Identifier;",
            at = @At("RETURN"),
            cancellable = true
    )
    private void nickhider$applyPlayerSkinPolicy(CallbackInfoReturnable<Identifier> cir) {
        cir.setReturnValue(SkinPolicy.forPlayer((ClientPlayerEntity) (Object) this, cir.getReturnValue()));
    }
}
