package io.izzel.arclight.fabric.mixin.compat.modprotocol;

import io.izzel.arclight.common.bridge.core.server.network.ServerStatusPacketListenerImplBridge;
import io.izzel.arclight.common.mod.mixins.annotation.LoadIfMod;
import net.fabricmc.fabric.impl.modprotocol.ModProtocolHolder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.status.ServerStatus;
import net.minecraft.server.network.ServerStatusPacketListenerImpl;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import java.util.Optional;

@LoadIfMod(modid = "fabric-mod-protocol-api-v1", condition = LoadIfMod.ModCondition.PRESENT)
@Mixin(ServerStatusPacketListenerImpl.class)
public abstract class ServerStatusPacketListenerImplMixin_Fabric implements ServerStatusPacketListenerImplBridge {

    @Shadow @Final private ServerStatus status;

    @Override
    public ServerStatus bridge$platform$createServerStatus(Component description, Optional<ServerStatus.Players> players, Optional<ServerStatus.Version> version, Optional<ServerStatus.Favicon> favicon, boolean enforcesSecureChat, Optional<String> contact) {
        var response = new ServerStatus(description, players, version, favicon, enforcesSecureChat, contact);
        var original = ModProtocolHolder.of(this.status);
        var target = ModProtocolHolder.of(response);
        var protocols = original.fabric$getModProtocol();
        if (protocols != null) {
            target.fabric$setModProtocol(protocols);
        }
        target.fabric$setAlwaysCompatible(original.fabric$getAlwaysCompatible());
        return response;
    }
}
