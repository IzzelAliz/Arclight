package io.izzel.arclight.common.mixin.core.commands;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.izzel.arclight.api.ArclightPlatform;
import io.izzel.arclight.common.bridge.core.commands.CommandContextBridge;
import io.izzel.arclight.common.mod.mixins.annotation.OnlyInPlatform;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.ParseContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ParseContext.class)
public interface ParseContextMixin {

    @OnlyInPlatform({ArclightPlatform.VANILLA, ArclightPlatform.FABRIC, ArclightPlatform.FORGE})
    @Mixin(ParseContext.class)
    interface Selector {
        @ModifyExpressionValue(method = "allowsSelectors()Z", require = 1, allow = 1,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/commands/ParseContext;permissions()Lnet/minecraft/server/permissions/PermissionSet;"))
        private PermissionSet arclight$selectorPermissions(PermissionSet permissions) {
            return CommandContextBridge.selectorPermissions(permissions, (ParseContext) (Object) this);
        }
    }

    @Inject(method = "of(Lnet/minecraft/commands/CommandSourceStack;)Lnet/minecraft/commands/ParseContext;", at = @At("RETURN"), require = 1)
    private static void arclight$source(CommandSourceStack source, CallbackInfoReturnable<ParseContext> cir) {
        if (cir.getReturnValue() instanceof CommandContextBridge.Mutable context) {
            context.bridge$setCommandSource(source);
        }
    }

    @Inject(method = "of(Lnet/minecraft/server/level/ServerPlayer;)Lnet/minecraft/commands/ParseContext;", at = @At("RETURN"), require = 1)
    private static void arclight$player(ServerPlayer player, CallbackInfoReturnable<ParseContext> cir) {
        if (cir.getReturnValue() instanceof CommandContextBridge.Mutable context) {
            context.bridge$setCommandSource(player.createCommandSourceStack());
        }
    }
}
