package io.izzel.arclight.common.mixin.core.commands;

import io.izzel.arclight.common.bridge.core.commands.CommandContextBridge;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.ParseContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ParseContext.Simple.class)
public abstract class SimpleParseContextMixin implements CommandContextBridge.Mutable {
    @Unique private CommandSourceStack arclight$commandSource;

    @Override
    public void bridge$setCommandSource(CommandSourceStack stack) {
        this.arclight$commandSource = stack;
    }

    @Override
    public CommandSourceStack legacyCommandSourceStack() {
        return this.arclight$commandSource;
    }
}
