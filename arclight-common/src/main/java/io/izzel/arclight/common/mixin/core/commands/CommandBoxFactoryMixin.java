package io.izzel.arclight.common.mixin.core.commands;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.mojang.brigadier.CommandDispatcher;
import io.izzel.arclight.common.bridge.core.commands.CommandBoxBridge;
import io.izzel.arclight.common.bridge.core.commands.NodeConverterBridge;
import net.minecraft.commands.CommandBox;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.ParseBox;
import net.minecraft.commands.ParseContext;
import net.minecraft.commands.SuggestionBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({ParseBox.class, SuggestionBox.class})
public abstract class CommandBoxFactoryMixin {

    // Keep the converter that populated this box: its identity map includes redirects to the root.
    @WrapOperation(method = "fromFullTree", require = 1, allow = 1, at = {
        @At(value = "INVOKE", target = "Lnet/minecraft/commands/ParseBox$ParseNodeConverter;convert(Lcom/mojang/brigadier/CommandDispatcher;)Lcom/mojang/brigadier/CommandDispatcher;"),
        @At(value = "INVOKE", target = "Lnet/minecraft/commands/SuggestionBox$SuggestionNodeConverter;convert(Lcom/mojang/brigadier/CommandDispatcher;)Lcom/mojang/brigadier/CommandDispatcher;")
    })
    @SuppressWarnings("unchecked")
    private static <T extends ParseContext> CommandDispatcher<T> arclight$captureConverter(
            @Coerce Object converter, CommandDispatcher<CommandSourceStack> input, Operation<CommandDispatcher<T>> original,
            @Share("arclight$converter") LocalRef<NodeConverterBridge<CommandSourceStack, T>> ref) {
        ref.set((NodeConverterBridge<CommandSourceStack, T>) converter);
        return original.call(converter, input);
    }

    @Inject(method = "fromFullTree", at = @At("RETURN"), require = 1, allow = 1)
    @SuppressWarnings("unchecked")
    private static <T extends ParseContext> void arclight$bindConverter(CallbackInfoReturnable<CommandBox<T>> cir,
            @Share("arclight$converter") LocalRef<NodeConverterBridge<CommandSourceStack, T>> ref) {
        ((CommandBoxBridge<T>) cir.getReturnValue()).bridge$setNodeConverter(ref.get());
    }
}
