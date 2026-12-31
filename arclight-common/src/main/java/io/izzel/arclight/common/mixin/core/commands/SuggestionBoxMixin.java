package io.izzel.arclight.common.mixin.core.commands;

import com.llamalad7.mixinextras.injector.ModifyReceiver;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.tree.CommandNode;
import io.izzel.arclight.common.bridge.core.commands.CommandsBridge;
import io.izzel.arclight.common.mod.compat.CommandNodeHooks;
import net.minecraft.commands.SuggestionBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(SuggestionBox.class)
public abstract class SuggestionBoxMixin {

    @Redirect(method = "fillUsableCommands(Lcom/mojang/brigadier/tree/CommandNode;Lcom/mojang/brigadier/tree/CommandNode;Ljava/lang/Object;Ljava/util/Map;)V", require = 1, allow = 1,
        at = @At(value = "INVOKE", remap = false, target = "Lcom/mojang/brigadier/tree/CommandNode;canUse(Ljava/lang/Object;)Z"))
    private static <S> boolean arclight$canUse(CommandNode<S> node, S source) {
        return CommandsBridge.showNode(node, source) && CommandNodeHooks.canUse(node, source);
    }

    @ModifyReceiver(method = "fillUsableCommands", require = 1, allow = 1,
        at = @At(value = "INVOKE", remap = false, target = "Lcom/mojang/brigadier/builder/ArgumentBuilder;build()Lcom/mojang/brigadier/tree/CommandNode;"))
    private static ArgumentBuilder<?, ?> arclight$dimensionSuggestions(ArgumentBuilder<?, ?> builder,
                                                                       @Local(argsOnly = true, index = 2) Object source) {
        return CommandsBridge.prepareSuggestions(builder, source);
    }
}
