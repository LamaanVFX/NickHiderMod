package org.polyfrost.nickhider.mixin;

import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.resource.Identifier;
import org.polyfrost.nickhider.config.NickHiderConfig;
import org.polyfrost.nickhider.util.ClientAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.UUID;

/** Keeps tab-list skins consistent with the in-world player renderer. */
@Mixin(PlayerListEntry.class)
public abstract class MixinPlayerListEntry {
    @Inject(method = "getSkinTexture", at = @At("HEAD"), cancellable = true)
    private void nickhider$selectTabSkin(CallbackInfoReturnable<Identifier> cir) {
        Object entry = this;
        boolean self = ClientAccess.isLocalPlayer(entry);
        UUID uuid = ClientAccess.uuidOf(entry);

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
                || (NickHiderConfig.hideNpcSkins && !ClientAccess.isListed(entry))) {
            Identifier fallback = ClientAccess.defaultSkinTexture(uuid);
            if (fallback != null) cir.setReturnValue(fallback);
        }
    }
}
