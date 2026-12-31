package io.izzel.arclight.neoforge.mixin.neoforge;

import com.llamalad7.mixinextras.injector.ModifyReceiver;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.tree.CommandNode;
import io.izzel.arclight.common.bridge.core.commands.CommandsBridge;
import net.minecraft.server.permissions.PermissionSetSupplier;
import net.neoforged.neoforge.server.command.CommandHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = CommandHelper.class, remap = false)
public abstract class CommandHelperMixin {

    @WrapOperation(method = "mergeCommandNode", require = 1, allow = 1,
        at = @At(value = "INVOKE", target = "Lcom/mojang/brigadier/tree/CommandNode;canUse(Ljava/lang/Object;)Z"))
    private static boolean arclight$visibleCommand(CommandNode<?> node, Object source, Operation<Boolean> original) {
        return CommandsBridge.showNode(node, source) && original.call(node, source);
    }

    @ModifyReceiver(method = "toResult", require = 1, allow = 1,
        at = @At(value = "INVOKE", remap = false, target = "Lcom/mojang/brigadier/builder/ArgumentBuilder;build()Lcom/mojang/brigadier/tree/CommandNode;"))
    private static ArgumentBuilder<?, ?> arclight$dimensionSuggestions(ArgumentBuilder<?, ?> builder,
                                                                       @Local(argsOnly = true, index = 2) PermissionSetSupplier source) {
        return CommandsBridge.prepareSuggestions(builder, source);
    }
}
