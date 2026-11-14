package org.polyfrost.nickhider.mixin;

import net.minecraft.client.gui.chat.ChatGui;
import net.minecraft.text.Text;
import org.polyfrost.nickhider.util.HypixelNickCapture;
import org.polyfrost.nickhider.util.NameRewriter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Rewrites incoming chat Text trees once when they enter the legacy ChatGui history.
 * This is the OneClient/Feather 1.8.9 ChatGui.addMessage(Text, int) path.
 */
@Mixin(ChatGui.class)
public abstract class MixinChatComponent {
    @ModifyVariable(
            method = "addMessage(Lnet/minecraft/text/Text;I)V",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 0
    )
    private Text nickhider$rewriteIncomingChat(Text message) {
        // Hypixel's generated /nick name is disclosed in its setup-book notice. Capture that
        // self alias from the raw incoming component before applying the replacement.
        HypixelNickCapture.observeChat(message);
        return NameRewriter.rewriteComponent(message);
    }
}
