package org.polyfrost.nickhider.mixin;

import org.polyfrost.nickhider.util.NameRewriter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Mellow 7.1.3 builds each extended-tab cell in getColumnValue().
 * Column index 2 is the Name column (confirmed in Mellow's bytecode: it appends player tags
 * to column 2). Match only the authenticated IGN in the returned Name cell; no PlayerInfo
 * identity/UUID assumption is needed, and a denicked enemy name cannot match our IGN.
 */
@Pseudo
@Mixin(targets = "com.roxiun.mellow.feature.stats.tab.ExtendedStatsTabOverlay", remap = false)
public abstract class MixinMellowExtendedStatsTabOverlay {
    @Inject(
            method = "getColumnValue(Lnet/minecraft/unmapped/C_97147141;ILcom/roxiun/mellow/stats/StatScope;)Ljava/lang/String;",
            at = @At("RETURN"),
            cancellable = true,
            remap = false
    )
    private void nickhider$rewriteOwnMellowName(@Coerce Object playerInfoObject, int column,
                                                 @Coerce Object scope,
                                                 CallbackInfoReturnable<String> cir) {
        if (column != 2) return;

        String original = cir.getReturnValue();
        String rewritten = NameRewriter.rewriteLocalDisplayText(original);
        if (rewritten != null && !rewritten.equals(original)) {
            cir.setReturnValue(rewritten);
        }
    }
}
