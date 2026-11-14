package org.polyfrost.nickhider.mixin;

import net.minecraft.client.Minecraft;
import org.polyfrost.nickhider.util.HypixelNickCapture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hypixel discloses a generated nickname in the book opened by /nick.
 * Capture its page data when Minecraft opens the screen. The capture utility inspects only
 * fields belonging to that newly opened screen, never the player/world object graph.
 */
@Mixin(Minecraft.class)
public abstract class MixinMinecraftScreen {
    @Inject(method = "openScreen", at = @At("TAIL"), require = 0)
    private void nickhider$captureHypixelNickBook(@Coerce Object screen, CallbackInfo ci) {
        HypixelNickCapture.captureFromScreen(screen);
    }
}
