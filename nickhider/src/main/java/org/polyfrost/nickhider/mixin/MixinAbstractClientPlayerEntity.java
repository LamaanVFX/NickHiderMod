package org.polyfrost.nickhider.mixin;

import net.minecraft.client.entity.living.player.ClientPlayerEntity;
import net.minecraft.resource.Identifier;
import org.polyfrost.nickhider.config.NickHiderConfig;
import org.polyfrost.nickhider.util.ClientAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.UUID;

/** Applies skin policy to the 1.8.9 Feather-mapped client player entity. */
@Mixin(ClientPlayerEntity.class)
public abstract class MixinAbstractClientPlayerEntity {
    @Inject(method = "getSkinTextureLocation", at = @At("HEAD"), cancellable = true)
    private void nickhider$selectRenderedSkin(CallbackInfoReturnable<Identifier> cir) {
        Object player = this;
        boolean self = ClientAccess.isLocalPlayer(player);
        UUID uuid = ClientAccess.uuidOf(player);

        if (self) {
            // Never replace the authenticated account's real skin when this option is enabled.
            if (NickHiderConfig.useRealSkinForSelf) return;
            if (NickHiderConfig.hideSkins) {
                Identifier fallback = ClientAccess.defaultSkinTexture(uuid);
                if (fallback != null) cir.setReturnValue(fallback);
            }
            return;
        }

        // This is intentionally separate from Hide Skins: it is the explicit global substitution.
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
