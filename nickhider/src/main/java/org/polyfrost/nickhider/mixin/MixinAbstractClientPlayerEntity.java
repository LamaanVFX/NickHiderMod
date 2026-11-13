package org.polyfrost.nickhider.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.living.player.ClientPlayerEntity;
import net.minecraft.resource.Identifier;
import org.polyfrost.nickhider.util.ClientAccess;
import org.polyfrost.nickhider.util.NameRewriter;
import org.polyfrost.nickhider.util.SkinPolicy;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Applies skin policy and refreshes cached session data from the local player's tick. */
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

    @Inject(method = "tick()V", at = @At("TAIL"))
    private void nickhider$refreshClientCaches(CallbackInfo ci) {
        if ((Object) this != Minecraft.getInstance().player) return;
        ClientAccess.refreshIfDue();
        NameRewriter.refresh();
        SkinPolicy.tick();
    }
}
