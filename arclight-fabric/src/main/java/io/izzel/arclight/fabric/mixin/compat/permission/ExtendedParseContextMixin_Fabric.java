package io.izzel.arclight.fabric.mixin.compat.permission;

import io.izzel.arclight.common.bridge.core.commands.CommandContextBridge;
import io.izzel.arclight.common.mod.mixins.annotation.LoadIfMod;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.ParseContext;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;

@Pseudo
@LoadIfMod(modid = "fabric-permission-api-v1", condition = LoadIfMod.ModCondition.PRESENT)
@Mixin(targets = "net.fabricmc.fabric.impl.permission.ExtendedParseContext", remap = false)
public abstract class ExtendedParseContextMixin_Fabric implements CommandContextBridge.Mutable {

    @Shadow @Final private ParseContext context;

    @Override
    public void bridge$setCommandSource(CommandSourceStack stack) {
        if (this.context instanceof CommandContextBridge.Mutable mutable) {
            mutable.bridge$setCommandSource(stack);
        }
    }

    @Override
    public @Nullable CommandSourceStack legacyCommandSourceStack() {
        return CommandContextBridge.source(this.context);
    }
}
