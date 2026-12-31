package io.izzel.arclight.common.mixin.core.server;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.izzel.arclight.common.bridge.core.commands.CommandContextBridge;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.ParseContext;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.server.ServerFunctionLibrary;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerFunctionLibrary.class)
public abstract class ServerFunctionLibraryMixin {

    @ModifyExpressionValue(method = "lambda$new$1", require = 1, allow = 1,
        at = @At(value = "NEW", target = "net/minecraft/commands/ParseContext$Simple"))
    private ParseContext.Simple arclight$compilationSource(ParseContext.Simple context) {
        ((CommandContextBridge.Mutable) (Object) context).bridge$setCommandSource(new CommandSourceStack(
            CommandSource.NULL, Vec3.ZERO, Vec2.ZERO, null, context.permissions(), CommonComponents.EMPTY, null));
        return context;
    }
}
