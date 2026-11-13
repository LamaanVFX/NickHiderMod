package org.polyfrost.nickhider.mixin;

import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.resource.Identifier;
import org.polyfrost.nickhider.config.NickHiderConfig;
import org.polyfrost.nickhider.util.ClientAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.UUID;

/** Applies the skin policy to the in-world player renderer without changing profiles or server data. */
@Mixin(AbstractClientPlayerEntity.class)
public abstract class MixinAbstractClientPlayerEntity {
    @Inject(method = "getSkinTexture", at = @At("HEAD"), cancellable = true)
    private void nickhider$selectRenderedSkin(CallbackInfoReturnable<Identifier> cir) {
        Object player = this;
        boolean self = ClientAccess.isLocalPlayer(player);
        UUID uuid = ClientAccess.uuidOf(player);

        if (self) {
            if (NickHiderConfig.useRealSkinForSelf) return;
            if (NickHiderConfig.hideSkins) {
                Identifier fallback = ClientAccess.defaultSkinTexture(uuid);
                if (fallback != null) cir.setReturnValue(fallback);
            }
            return;
        }

        if (NickHiderConfig.useOwnSkinForAll) {
            Object ownTexture = ClientAccess.localSkinTexture();
            if (ownTexture instanceof Identifier) cir.setReturnValue((Identifier) ownTexture);
            return;
        }

        if (NickHiderConfig.hideSkins
                || (NickHiderConfig.hideNpcSkins && !ClientAccess.isListed(player))) {
            Identifier fallback = ClientAccess.defaultSkinTexture(uuid);
            if (fallback != null) cir.setReturnValue(fallback);
        }
    }
}
