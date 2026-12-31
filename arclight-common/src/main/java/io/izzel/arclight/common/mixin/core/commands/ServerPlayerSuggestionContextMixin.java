package io.izzel.arclight.common.mixin.core.commands;

import io.izzel.arclight.common.bridge.core.server.level.ServerPlayerBridge;
import net.minecraft.commands.ServerPlayerSuggestionContext;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Collection;

@Mixin(ServerPlayerSuggestionContext.class)
public abstract class ServerPlayerSuggestionContextMixin {

    @Shadow @Final private ServerPlayer serverPlayer;
    @Shadow @Final private MinecraftServer server;

    @Inject(method = "onlinePlayerNames()Ljava/util/Collection;", at = @At("HEAD"), cancellable = true, require = 1, allow = 1)
    private void arclight$visiblePlayerNames(CallbackInfoReturnable<Collection<String>> cir) {
        var viewer = ((ServerPlayerBridge) this.serverPlayer).bridge$getBukkitEntity();
        if (!viewer.hasPermission("paper.bypass-visibility.tab-completion")) {
            cir.setReturnValue(this.server.getPlayerList().getPlayers().stream()
                .filter(player -> viewer.canSee(((ServerPlayerBridge) player).bridge$getBukkitEntity()))
                .map(player -> player.getGameProfile().name())
                .toList());
        }
    }
}
