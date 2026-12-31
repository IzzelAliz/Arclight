package io.izzel.arclight.common.mixin.core.commands.suggestions;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import io.izzel.arclight.common.bridge.core.commands.CommandContextBridge;
import net.minecraft.commands.suggestions.CustomSuggestion;
import net.minecraft.commands.suggestions.ServerOnlyCustomSuggestion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CustomSuggestion.class)
public interface CustomSuggestionMixin {

    @Inject(method = "castOrThrow", cancellable = true, require = 1, allow = 1,
        at = @At(value = "NEW", target = "java/lang/UnsupportedOperationException"))
    @SuppressWarnings("unchecked")
    private static <T> void arclight$legacySuggestions(SuggestionProvider<T> original,
                                                      CallbackInfoReturnable<CustomSuggestion.BrigadierWrapper<T>> cir) {
        cir.setReturnValue(new CustomSuggestion.BrigadierWrapper<>((ServerOnlyCustomSuggestion) (server, context, builder) -> {
            var source = CommandContextBridge.source(context.getSource());
            return original.getSuggestions(((CommandContext<T>) context).copyFor((T) source), builder);
        }));
    }
}
