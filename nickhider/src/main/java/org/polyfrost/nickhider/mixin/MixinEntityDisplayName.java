package org.polyfrost.nickhider.mixin;

import net.minecraft.entity.Entity;
import net.minecraft.text.Text;
import org.polyfrost.nickhider.util.NameRewriter;
import org.polyfrost.nickhider.util.NametagRewriteContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Rewrites the component only while its owning entity's in-world nametag is being rendered. */
@Mixin(Entity.class)
public abstract class MixinEntityDisplayName {
    @Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true, require = 0)
    private void nickhider$rewriteInWorldDisplayName(CallbackInfoReturnable<Text> cir) {
        if (!NametagRewriteContext.isCurrent((Entity) (Object) this)) return;

        Text original = cir.getReturnValue();
        Text rewritten = NameRewriter.rewriteComponent(original);
        if (rewritten != original) cir.setReturnValue(rewritten);
    }
}
