package org.polyfrost.nickhider.mixin;

import net.minecraft.entity.Entity;
import net.minecraft.text.Text;
import org.polyfrost.nickhider.util.NameRewriter;
import org.polyfrost.nickhider.util.NametagRewriteContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Rewrites Entity.getDisplayName() only while the local player's 1.8.9 overhead label is rendered.
 * This is upstream of formatting and font drawing, so it does not depend on TextRenderer hooks.
 */
@Mixin(Entity.class)
public abstract class MixinEntityDisplayName {
    @Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true)
    private void nickhider$rewriteLocalNametag(CallbackInfoReturnable<Text> cir) {
        if (!NametagRewriteContext.isLocalPlayer()) return;

        Text original = cir.getReturnValue();
        Text rewritten = NameRewriter.rewriteOwnComponent(original);
        if (rewritten != original) cir.setReturnValue(rewritten);
    }
}
