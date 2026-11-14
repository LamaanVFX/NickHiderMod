package org.polyfrost.nickhider.mixin;

import net.minecraft.client.gui.chat.ChatGui;
import net.minecraft.text.Text;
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
        return NameRewriter.rewriteComponent(message);
    }
}
