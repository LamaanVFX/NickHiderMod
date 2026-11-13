package org.polyfrost.nickhider.mixin;

import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.text.Text;
import org.polyfrost.nickhider.util.NameRewriter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Rewrites incoming chat Text trees once when they enter the chat history. This covers literal
 * text, nested siblings, and string/Text arguments in translatable messages without intercepting
 * unrelated UI text or running a regex from every font draw.
 */
@Mixin(ChatComponent.class)
public abstract class MixinChatComponent {
    @ModifyVariable(
            method = "addMessage(Lnet/minecraft/text/Text;IIZ)V",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 0
    )
    private Text nickhider$rewriteIncomingChat(Text message) {
        return NameRewriter.rewriteComponent(message);
    }
}
