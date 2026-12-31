package io.izzel.arclight.common.mixin.core.server.network;

import com.google.gson.Gson;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import com.mojang.authlib.properties.Property;
import com.mojang.util.UndashedUuid;
import io.izzel.arclight.common.bridge.core.network.ConnectionBridge;
import io.izzel.arclight.common.mod.util.VelocitySupport;
import io.izzel.arclight.mixin.Decorate;
import io.izzel.arclight.mixin.DecorationOps;
import io.izzel.arclight.mixin.Local;
import io.papermc.paper.adventure.PaperAdventure;
import io.papermc.paper.configuration.GlobalConfiguration;
import net.kyori.adventure.text.TranslatableComponent;
import net.minecraft.SharedConstants;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.handshake.ClientIntentionPacket;
import net.minecraft.network.protocol.login.ClientboundLoginDisconnectPacket;
import net.minecraft.server.network.ServerHandshakePacketListenerImpl;
import org.apache.logging.log4j.LogManager;
import org.bukkit.Bukkit;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.HashMap;

@Mixin(ServerHandshakePacketListenerImpl.class)
public abstract class ServerHandshakePacketListenerImplMixin {

    private static final Gson gson = new Gson();
    private static final java.util.regex.Pattern HOST_PATTERN = java.util.regex.Pattern.compile("[0-9a-f\\.:]{0,45}");
    private static final HashMap<InetAddress, Long> throttleTracker = new HashMap<>();
    private static int throttleCounter = 0;

    // @formatter:off
    @Shadow @Final private Connection connection;
    // @formatter:on

    @Inject(method = "handleIntention(Lnet/minecraft/network/protocol/handshake/ClientIntentionPacket;)V", require = 1, allow = 1,
        slice = @Slice(from = @At(value = "FIELD", target = "Lnet/minecraft/server/network/ServerHandshakePacketListenerImpl;CONNECTION_REJECTED_REASON:Lnet/minecraft/network/chat/Component;"),
            to = @At(value = "INVOKE", target = "Lnet/minecraft/network/protocol/handshake/ClientIntentionPacket;intention()Lnet/minecraft/network/protocol/handshake/ClientIntent;", ordinal = 0)),
        at = @At(value = "INVOKE", target = "Lnet/minecraft/network/Connection;disconnect(Lnet/minecraft/network/chat/Component;)V", shift = At.Shift.AFTER))
    private void arclight$rejectedHandshake(ClientIntentionPacket packet, CallbackInfo ci) {
        ((ConnectionBridge) this.connection).bridge$setHandshakeMetadata(packet.protocolVersion(),
            com.destroystokyo.paper.network.PaperNetworkClient.prepareVirtualHost(packet.hostName(), packet.port()));
    }

    // Don't inject at head to ensure executed after Forge check
    // See the corresponding mixin on Forge side
    @Inject(method = "handleIntention", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/protocol/handshake/ClientIntentionPacket;intention()Lnet/minecraft/network/protocol/handshake/ClientIntent;"))
    private void arclight$setHostName(ClientIntentionPacket packet, CallbackInfo ci) {
        ConnectionBridge bridge = (ConnectionBridge) this.connection;
        bridge.bridge$setHandshakeMetadata(packet.protocolVersion(), com.destroystokyo.paper.network.PaperNetworkClient.prepareVirtualHost(packet.hostName(), packet.port()));
        bridge.bridge$setHostname(packet.hostName() + ":" + packet.port());
    }

    @Inject(method = "beginLogin", cancellable = true, at = @At(value = "INVOKE", shift = At.Shift.AFTER, target = "Lnet/minecraft/network/Connection;setupOutboundProtocol(Lnet/minecraft/network/ProtocolInfo;)V"))
    private void arclight$throttler(ClientIntentionPacket packet, boolean bl, CallbackInfo ci) {
        try {
            long currentTime = System.currentTimeMillis();
            long connectionThrottle = Bukkit.getServer().getConnectionThrottle();
            InetAddress address = ((InetSocketAddress) this.connection.getRemoteAddress()).getAddress();
            synchronized (throttleTracker) {
                if (throttleTracker.containsKey(address) && !"127.0.0.1".equals(address.getHostAddress()) && currentTime - throttleTracker.get(address) < connectionThrottle) {
                    throttleTracker.put(address, currentTime);
                    var component = Component.literal("Connection throttled! Please wait before reconnecting.");
                    this.connection.send(new ClientboundLoginDisconnectPacket(component));
                    this.connection.disconnect(component);
                    ci.cancel();
                    return;
                }
                throttleTracker.put(address, currentTime);
                ++throttleCounter;
                if (throttleCounter > 200) {
                    throttleCounter = 0;
                    throttleTracker.entrySet().removeIf(entry -> entry.getValue() > connectionThrottle);
                }
            }
        } catch (Throwable t) {
            LogManager.getLogger().debug("Failed to check connection throttle", t);
        }
    }

    @Decorate(method = "beginLogin(Lnet/minecraft/network/protocol/handshake/ClientIntentionPacket;Z)V", inject = true, require = 1, allow = 1,
        at = @At(value = "NEW", target = "(Lnet/minecraft/network/chat/Component;)Lnet/minecraft/network/protocol/login/ClientboundLoginDisconnectPacket;"))
    private void arclight$versionMismatch(ClientIntentionPacket packet, boolean transfer,
                                          @Local(ordinal = 0) Component reason) throws Throwable {
        var config = GlobalConfiguration.get();
        // The native listener can bind before PlayerList initializes the full configuration.
        if (config != null) {
            var version = SharedConstants.getCurrentVersion();
            var kick = config.messages.kick;
            var message = packet.protocolVersion() < version.protocolVersion() ? kick.outdatedClient : kick.outdatedServer;
            if (message instanceof TranslatableComponent translatable && translatable.arguments().isEmpty()) {
                message = translatable.arguments(net.kyori.adventure.text.Component.text(version.name()));
            } else {
                message = message.replaceText(builder -> builder.matchLiteral("%s").replacement(version.name()));
            }
            reason = PaperAdventure.asVanilla(message);
            DecorationOps.blackhole().invoke(reason);
        }
    }

    @Inject(method = "beginLogin", cancellable = true, at = @At(value = "INVOKE", shift = At.Shift.AFTER, target = "Lnet/minecraft/network/Connection;setupInboundProtocol(Lnet/minecraft/network/ProtocolInfo;Lnet/minecraft/network/PacketListener;)V"))
    private void arclight$proxySupport(ClientIntentionPacket packet, boolean bl, CallbackInfo ci,
                                      @Share(value = "handled", namespace = "arclight:player-handshake") LocalBooleanRef handled) {
        if (handled.get()) {
            return;
        }
        if (!VelocitySupport.isEnabled()) {
            String[] split = packet.hostName().split("\00");
            if (GlobalConfiguration.get().proxies.bungeeCord.enabled) {
                if ((split.length == 3 || split.length == 4) && (HOST_PATTERN.matcher(split[1]).matches())) {
                    ((ConnectionBridge) this.connection).bridge$setHostname(split[0]);
                    this.connection.address = new InetSocketAddress(split[1], ((InetSocketAddress) this.connection.getRemoteAddress()).getPort());
                    ((ConnectionBridge) this.connection).bridge$setSpoofedUUID(UndashedUuid.fromStringLenient(split[2]));
                } else {
                    var component = Component.literal("If you wish to use IP forwarding, please enable it in your BungeeCord config as well!");
                    this.connection.send(new ClientboundLoginDisconnectPacket(component));
                    this.connection.disconnect(component);
                    ci.cancel();
                    return;
                }
                if (split.length == 4) {
                    ((ConnectionBridge) this.connection).bridge$setSpoofedProfile(gson.fromJson(split[3], Property[].class));
                }
            } else if ((split.length == 3 || split.length == 4) && (HOST_PATTERN.matcher(split[1]).matches())) {
                Component component = Component.literal("Unknown data in login hostname, did you forget to enable BungeeCord in spigot.yml?");
                this.connection.send(new ClientboundLoginDisconnectPacket(component));
                this.connection.disconnect(component);
                ci.cancel();
            }
        }
    }
}
