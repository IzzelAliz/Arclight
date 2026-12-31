package io.izzel.arclight.common.mixin.core.server.network;

import com.destroystokyo.paper.event.server.PaperServerListPingEvent;
import com.destroystokyo.paper.network.PaperLegacyStatusClient;
import com.destroystokyo.paper.network.PaperNetworkClient;
import io.izzel.arclight.common.mod.server.ArclightServer;
import io.izzel.arclight.mixin.Decorate;
import io.izzel.arclight.mixin.DecorationOps;
import io.izzel.arclight.mixin.Local;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import net.minecraft.network.ServerConnectionDetails;
import net.minecraft.server.ServerInfo;
import net.minecraft.server.network.LegacyProtocolUtils;
import net.minecraft.server.network.LegacyQueryHandler;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.net.InetSocketAddress;
import java.util.Locale;

@Mixin(LegacyQueryHandler.class)
public abstract class LegacyQueryHandlerEventMixin {

    @Decorate(method = "channelRead(Lio/netty/channel/ChannelHandlerContext;Ljava/lang/Object;)V",
        inject = true, at = @At("HEAD"), require = 1, allow = 1)
    private void arclight$legacyRequestDefaults(@Local(allocate = "arclightLegacyProtocol") int protocol,
                                               @Local(allocate = "arclightLegacyVirtualHost") InetSocketAddress virtualHost,
                                               @Local(allocate = "arclightLegacyPingCancelled") boolean cancelled) throws Throwable {
        protocol = 0;
        virtualHost = null;
        cancelled = false;
        DecorationOps.blackhole().invoke(protocol, virtualHost, cancelled);
    }

    @Decorate(method = "channelRead(Lio/netty/channel/ChannelHandlerContext;Ljava/lang/Object;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/server/network/LegacyQueryHandler;readCustomPayloadPacket(Lio/netty/buffer/ByteBuf;)Lnet/minecraft/network/ServerConnectionDetails;"),
        require = 1, allow = 1)
    private ServerConnectionDetails arclight$legacyClientDetails(ByteBuf input,
                                                @Local(allocate = "arclightLegacyProtocol") int protocol,
                                                @Local(allocate = "arclightLegacyVirtualHost") InetSocketAddress virtualHost) throws Throwable {
        int start = input.readerIndex();
        ServerConnectionDetails details = (ServerConnectionDetails) DecorationOps.callsite().invoke(input);
        if (details != null) {
            // Inspect only an accepted native request, without advancing its reader index or changing validation.
            ByteBuf request = input.duplicate().readerIndex(start);
            request.readUnsignedByte();
            LegacyProtocolUtils.readLegacyString(request);
            request.readUnsignedShort();
            protocol = request.readUnsignedByte();
            virtualHost = PaperNetworkClient.prepareVirtualHost(details.host(), details.port());
            DecorationOps.blackhole().invoke(protocol, virtualHost);
        }
        return details;
    }

    @Decorate(method = "channelRead(Lio/netty/channel/ChannelHandlerContext;Ljava/lang/Object;)V",
        at = @At(value = "INVOKE", target = "Lorg/slf4j/Logger;debug(Ljava/lang/String;Ljava/lang/Object;)V", remap = false),
        require = 2, allow = 2)
    private void arclight$legacyPingLog(Logger logger, String message, Object address) throws Throwable {
        Object remote = ArclightServer.getMinecraftServer().logIPs() ? address : "<ip address withheld>";
        DecorationOps.callsite().invoke(logger, message, remote);
    }

    @Decorate(method = "channelRead(Lio/netty/channel/ChannelHandlerContext;Ljava/lang/Object;)V",
        at = @At(value = "INVOKE", target = "Lorg/slf4j/Logger;debug(Ljava/lang/String;Ljava/lang/Object;Ljava/lang/Object;)V", remap = false),
        require = 1, allow = 1)
    private void arclight$legacyPingHostLog(Logger logger, String message, Object address, Object details) throws Throwable {
        Object remote = ArclightServer.getMinecraftServer().logIPs() ? address : "<ip address withheld>";
        DecorationOps.callsite().invoke(logger, "Ping: (1.6) from {}", remote, (Object) null);
    }

    @SuppressWarnings("deprecation")
    @Decorate(method = "channelRead(Lio/netty/channel/ChannelHandlerContext;Ljava/lang/Object;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/server/network/LegacyQueryHandler;createVersion0Response(Lnet/minecraft/server/ServerInfo;)Ljava/lang/String;"),
        require = 1, allow = 1)
    private String arclight$legacyVersion0Event(ServerInfo server,
                                               @Local(ordinal = 0) ChannelHandlerContext ctx,
                                               @Local(allocate = "arclightLegacyPingCancelled") boolean cancelled) throws Throwable {
        String original = (String) DecorationOps.callsite().invoke(server);
        PaperServerListPingEvent event = PaperLegacyStatusClient.processRequest(ArclightServer.getMinecraftServer(),
            ctx.channel().remoteAddress(), 39, null);
        cancelled = event == null;
        DecorationOps.blackhole().invoke(cancelled);
        if (cancelled) {
            ctx.close();
            return original;
        }
        return String.format(Locale.ROOT, "%s§%d§%d", PaperLegacyStatusClient.getUnformattedMotd(event),
            event.getNumPlayers(), event.getMaxPlayers());
    }

    @SuppressWarnings("deprecation")
    @Decorate(method = "channelRead(Lio/netty/channel/ChannelHandlerContext;Ljava/lang/Object;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/server/network/LegacyQueryHandler;createVersion1Response(Lnet/minecraft/server/ServerInfo;)Ljava/lang/String;"),
        require = 1, allow = 1)
    private String arclight$legacyVersion1Event(ServerInfo server,
                                               @Local(ordinal = 0) ChannelHandlerContext ctx,
                                               @Local(allocate = "arclightLegacyProtocol") int protocol,
                                               @Local(allocate = "arclightLegacyVirtualHost") InetSocketAddress virtualHost,
                                               @Local(allocate = "arclightLegacyPingCancelled") boolean cancelled) throws Throwable {
        String original = (String) DecorationOps.callsite().invoke(server);
        boolean pingHost = protocol != 0;
        PaperServerListPingEvent event = PaperLegacyStatusClient.processRequest(ArclightServer.getMinecraftServer(),
            ctx.channel().remoteAddress(), pingHost ? protocol : LegacyProtocolUtils.FAKE_PROTOCOL_VERSION, virtualHost);
        cancelled = event == null;
        DecorationOps.blackhole().invoke(cancelled);
        if (cancelled) {
            ctx.close();
            return original;
        }
        return String.format(Locale.ROOT, "§1\u0000%d\u0000%s\u0000%s\u0000%d\u0000%d",
            event.getProtocolVersion(), event.getVersion(),
            PaperLegacyStatusClient.getMotd(event),
            event.getNumPlayers(), event.getMaxPlayers());
    }

    @Decorate(method = "channelRead(Lio/netty/channel/ChannelHandlerContext;Ljava/lang/Object;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/server/network/LegacyQueryHandler;sendFlushAndClose(Lio/netty/channel/ChannelHandlerContext;Lio/netty/buffer/ByteBuf;)V"),
        require = 2, expect = 2, allow = 2)
    private void arclight$legacySendResponse(ChannelHandlerContext ctx, ByteBuf response,
                                            @Local(allocate = "arclightLegacyPingCancelled") boolean cancelled) throws Throwable {
        if (cancelled) {
            // Do not cancel channelRead inside its try/finally: the native tail still releases the input
            // and disables its normal-handshake fallback. Only the unsent response is ours to release.
            response.release();
            return;
        }
        DecorationOps.callsite().invoke(ctx, response);
    }
}
