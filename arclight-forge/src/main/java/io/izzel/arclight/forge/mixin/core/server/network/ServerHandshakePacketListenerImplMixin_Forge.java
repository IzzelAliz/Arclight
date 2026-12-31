package io.izzel.arclight.forge.mixin.core.server.network;

import com.google.gson.Gson;
import com.mojang.authlib.properties.Property;
import io.izzel.arclight.common.mod.util.VelocitySupport;
import io.papermc.paper.configuration.GlobalConfiguration;
import net.minecraft.network.ServerConnectionDetails;
import net.minecraft.network.protocol.handshake.ClientIntentionPacket;
import net.minecraft.server.network.ServerHandshakePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(ServerHandshakePacketListenerImpl.class)
public abstract class ServerHandshakePacketListenerImplMixin_Forge {

    private static final String EXTRA_DATA = "extraData";
    private static final Gson GSON = new Gson();

    @ModifyArg(method = "handleIntention", at = @At(value = "INVOKE", target = "Lnet/minecraftforge/server/ServerLifecycleHooks;handleServerLogin(Lnet/minecraft/network/protocol/handshake/ClientIntentionPacket;Lnet/minecraft/network/Connection;)Z"), index = 0)
    private ClientIntentionPacket arclight$handleSpecialLogin(ClientIntentionPacket packet) {
        if (VelocitySupport.isEnabled() || !GlobalConfiguration.get().proxies.bungeeCord.enabled) {
            return packet;
        }
        String[] split = packet.hostName().split("\0");
        if (split.length != 3 && split.length != 4) {
            return packet;
        }

        // Forge parses the query string. Keep the forwarding envelope on the original packet for beginLogin.
        String host = split[0];
        if (split.length == 4 && ServerConnectionDetails.fromIntentPacket(host, packet.port()).properties().get("FORGE") == null) {
            for (Property property : GSON.fromJson(split[3], Property[].class)) {
                if (!EXTRA_DATA.equals(property.name())) continue;
                String extraData = property.value().replace('\1', '\0');
                for (String part : extraData.split("\0")) {
                    if (part.matches("FORGE[0-9]*")) {
                        host += (host.contains("?") ? "&" : "?") + "FORGE=" + part.substring("FORGE".length());
                        break;
                    }
                    if (part.contains("?") && ServerConnectionDetails.fromIntentPacket(part, packet.port()).properties().get("FORGE") != null) {
                        host = part;
                        break;
                    }
                }
                break;
            }
        }
        return new ClientIntentionPacket(packet.protocolVersion(), host, packet.port(), packet.intention());
    }
}
