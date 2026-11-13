package org.polyfrost.nickhider.mixin;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.network.PlayerInfo;
import net.minecraft.resource.Identifier;
import org.polyfrost.nickhider.util.SkinPolicy;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Keeps tab-list face textures consistent with the in-world player skin policy. */
@Mixin(PlayerInfo.class)
public abstract class MixinPlayerInfo {
    @Shadow
    public abstract GameProfile getProfile();

    @Inject(
            method = "getSkinTexture()Lnet/minecraft/resource/Identifier;",
            at = @At("RETURN"),
            cancellable = true
    )
    private void nickhider$applyTabSkinPolicy(CallbackInfoReturnable<Identifier> cir) {
        cir.setReturnValue(SkinPolicy.forProfile(this.getProfile(), cir.getReturnValue()));
    }
}
