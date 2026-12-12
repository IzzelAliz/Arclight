package io.izzel.arclight.common.mod.plugin.messaging;

import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.plugin.Plugin;

public interface PluginChannelHandler {
    ArclightPluginChannel<?> channel();
    void updateChannel();
    void sendCustomPayload(Plugin src, CraftPlayer dst, byte[] data);

    default void sendCustomPayload(Plugin src, ServerCommonPacketListenerImpl dst, byte[] data) {
        dst.send(new ClientboundCustomPayloadPacket(new ArclightRawPayload(channel().getType(), data)));
    }
}
