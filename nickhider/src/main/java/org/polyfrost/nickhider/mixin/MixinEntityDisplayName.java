package org.polyfrost.nickhider.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.text.Text;
import org.polyfrost.nickhider.util.NameRewriter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Vanilla 1.8.9 Render.renderName obtains the overhead label from
 * entity.getDisplayName().getFormattedText(). Rewrite the component at its source for the local
 * player. This avoids depending on renderer wrappers or render-context mixin ordering.
 */
@Mixin(Entity.class)
public abstract class MixinEntityDisplayName {
    @Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true)
    private void nickhider$rewriteOwnDisplayName(CallbackInfoReturnable<Text> cir) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != (Object) this) return;

        Text original = cir.getReturnValue();
        Text rewritten = NameRewriter.rewriteOwnComponent(original);
        if (rewritten != original) cir.setReturnValue(rewritten);
    }
}
