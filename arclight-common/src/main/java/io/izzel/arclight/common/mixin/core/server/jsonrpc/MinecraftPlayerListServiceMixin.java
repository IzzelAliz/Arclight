package io.izzel.arclight.common.mixin.core.server.jsonrpc;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.server.dedicated.DedicatedPlayerList;
import net.minecraft.server.jsonrpc.internalapi.MinecraftPlayerListServiceImpl;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MinecraftPlayerListServiceImpl.class)
public abstract class MinecraftPlayerListServiceMixin {

    // PlayerService.kick disconnects after logging. Only the accepted disconnect removes the player.
    @WrapWithCondition(method = "remove(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/server/jsonrpc/methods/ClientInfo;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/server/dedicated/DedicatedPlayerList;remove(Lnet/minecraft/server/level/ServerPlayer;)V"),
        require = 1, allow = 1)
    private boolean arclight$deferRemoval(DedicatedPlayerList list, ServerPlayer player) {
        return false;
    }
}
