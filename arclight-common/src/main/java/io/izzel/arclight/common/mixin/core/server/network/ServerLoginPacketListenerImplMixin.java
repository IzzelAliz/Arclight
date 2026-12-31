package io.izzel.arclight.common.mixin.core.server.network;

import com.destroystokyo.paper.profile.CraftPlayerProfile;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import io.izzel.arclight.common.bridge.core.network.ConnectionBridge;
import io.izzel.arclight.common.bridge.core.server.MinecraftServerBridge;
import io.izzel.arclight.common.bridge.core.server.level.ServerPlayerBridge;
import io.izzel.arclight.common.bridge.core.server.network.ServerCommonPacketListenerImplBridge;
import io.izzel.arclight.common.bridge.core.server.network.ServerLoginPacketListenerImplBridge;
import io.izzel.arclight.common.bridge.core.server.players.PlayerListBridge;
import io.izzel.arclight.common.mod.util.ConnectionLoginValidation;
import io.izzel.arclight.common.mod.util.VelocitySupport;
import io.izzel.arclight.mixin.Decorate;
import io.izzel.arclight.mixin.DecorationOps;
import io.izzel.arclight.mixin.Local;
import io.papermc.paper.adventure.PaperAdventure;
import io.papermc.paper.connection.PaperPlayerLoginConnection;
import net.minecraft.DefaultUncaughtExceptionHandler;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.Connection;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.DisconnectionDetails;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.PacketProcessor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketUtils;
import net.minecraft.network.protocol.cookie.ServerboundCookieResponsePacket;
import net.minecraft.network.protocol.login.ClientboundCustomQueryPacket;
import net.minecraft.network.protocol.login.ServerboundCustomQueryAnswerPacket;
import net.minecraft.network.protocol.login.ServerboundHelloPacket;
import net.minecraft.network.protocol.login.ServerboundLoginAcknowledgedPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerConfigurationPacketListenerImpl;
import net.minecraft.server.network.ServerLoginPacketListenerImpl;
import net.minecraft.server.players.PlayerList;
import net.minecraft.util.Util;
import net.minecraft.util.crypto.SessionKeys;
import org.bukkit.Bukkit;
import org.bukkit.craftbukkit.CraftServer;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.craftbukkit.util.Waitable;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerPreLoginEvent;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import javax.annotation.Nullable;

@Mixin(ServerLoginPacketListenerImpl.class)
public abstract class ServerLoginPacketListenerImplMixin implements ServerLoginPacketListenerImplBridge, CraftPlayer.TransferCookieConnection, PacketProcessor.Handler {

    // @formatter:off
    @Shadow @Final private MinecraftServer server;
    @Shadow private volatile ServerLoginPacketListenerImpl.State state;
    @Shadow @Final public Connection connection;
    @Shadow @Final private static AtomicInteger UNIQUE_THREAD_ID;
    @Shadow @Final private static Logger LOGGER;
    @Shadow public abstract void disconnect(Component reason);
    @Shadow public abstract String getUserName();
    @Shadow @Nullable public String requestedUsername;
    @Shadow abstract void startOfflineClientVerification(GameProfile p_301095_);
    @Shadow protected abstract boolean isPlayerAlreadyInWorld(GameProfile p_298499_);
    @Shadow @Nullable public GameProfile resolvedUserProfile;
    @Shadow @Final public boolean transferred;
    // @formatter:on

    private static final java.util.regex.Pattern PROP_PATTERN = java.util.regex.Pattern.compile("\\w{0,16}");

    private ServerPlayer player;
    // Shared by the authenticator and server tick; pending logins must not start another task.
    @Unique private final AtomicBoolean arclight$appliedCompression = new AtomicBoolean();
    @Unique private volatile boolean arclight$preLoginStarted;
    @Unique private volatile boolean arclight$preLoginComplete;
    @Unique protected int velocityLoginMessageId = -1; // Paper added

    @Inject(method = "onDisconnect(Lnet/minecraft/network/DisconnectionDetails;)V", at = @At("RETURN"), require = 1, expect = 1, allow = 1)
    private void arclight$retireLoginPlayerScheduler(DisconnectionDetails details, CallbackInfo ci) {
        if (this.player == null || this.connection.getPacketListener() != (Object) this) {
            return;
        }
        var bridge = (ServerPlayerBridge) this.player;
        if (bridge.bridge$getTransferCookieConnection() != (Object) this) {
            return;
        }
        // canPlayerLogin creates the wrapper before returning this player; do not create a fallback.
        var craft = bridge.bridge$getBukkitEntity();
        if (craft.getHandleRaw() == this.player && !craft.taskScheduler.isRetired()) {
            craft.taskScheduler.retire();
        }
    }

    @Override
    public void onPacketError(Packet<?> packet, Exception exception) {
        LOGGER.error("Failed to handle packet {}, suppressing error", packet.type(), exception);
        this.server.execute(() -> this.disconnect(Connection.PACKET_HANDLER_ERROR_DISCONNECT_REASON));
    }

    @Override
    public Connection bridge$getConnection() {
        return this.connection;
    }

    @Override
    public @Nullable GameProfile bridge$getAuthenticatedProfile() {
        return this.resolvedUserProfile;
    }

    @Override
    public int bridge$getVelocityLoginId() {
        return this.velocityLoginMessageId;
    }

    public java.util.UUID requestedUuid;

    @Override
    public java.util.UUID bridge$getRequestedUuid() {
        return this.requestedUuid;
    }

    @Override
    public String bridge$getRequestedUsername() {
        return this.requestedUsername;
    }

    @Override
    public void bridge$disconnect(String s) {
        this.disconnect(Component.literal(s));
    }

    public void disconnect(final String s) {
        bridge$disconnect(s);
    }

    @Inject(method = "handleHello", at = @At(value = "FIELD", opcode = org.objectweb.asm.Opcodes.PUTFIELD,
        target = "Lnet/minecraft/server/network/ServerLoginPacketListenerImpl;requestedUsername:Ljava/lang/String;"), require = 1, allow = 1)
    private void arclight$captureUuid(ServerboundHelloPacket packet, CallbackInfo ci) {
        this.requestedUuid = packet.profileId();
    }

    @Inject(method = "handleHello", cancellable = true, require = 1, allow = 1,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/core/UUIDUtil;createOfflineProfile(Ljava/lang/String;)Lcom/mojang/authlib/GameProfile;"))
    private void arclight$offlineLogin(ServerboundHelloPacket packet, CallbackInfo ci) {
        ci.cancel();
        if (VelocitySupport.isEnabled()) {
            this.velocityLoginMessageId = ThreadLocalRandom.current().nextInt(Integer.MAX_VALUE);
            this.connection.send(new ClientboundCustomQueryPacket(this.velocityLoginMessageId, VelocitySupport.createPacket()));
            return;
        }
        var thread = bridge$newHandleThread("User Authenticator #" + UNIQUE_THREAD_ID.incrementAndGet(), () -> {
            try {
                bridge$preLogin(arclight$createOfflineProfile(this.connection, this.requestedUsername));
            } catch (Exception ex) {
                disconnect(Component.translatable("multiplayer.disconnect.unverified_username"));
                LOGGER.warn("Exception verifying {} ", this.requestedUsername, ex);
            }
        });
        thread.setUncaughtExceptionHandler(new DefaultUncaughtExceptionHandler(LOGGER));
        thread.start();
    }

    private static GameProfile arclight$createOfflineProfile(Connection connection, String name) {
        UUID uuid;
        if (((ConnectionBridge) connection).bridge$getSpoofedUUID() != null) {
            uuid = ((ConnectionBridge) connection).bridge$getSpoofedUUID();
        } else {
            uuid = UUIDUtil.createOfflinePlayerUUID(name);
        }

        var properties = com.google.common.collect.ImmutableMultimap
            .<String, Property>builder();

        if (((ConnectionBridge) connection).bridge$getSpoofedProfile() != null) {
            for (Property property : ((ConnectionBridge) connection).bridge$getSpoofedProfile()) {
                if (!PROP_PATTERN.matcher(property.name()).matches()) continue;
                properties.put(property.name(), property);
            }
        }

        return new GameProfile(
            uuid,
            name,
            new com.mojang.authlib.properties.PropertyMap(properties.build())
        );
    }

    @Inject(method = "verifyLoginAndFinishConnectionSetup", at = @At("HEAD"), cancellable = true)
    private void arclight$ensurePreLogin(GameProfile gameProfile, CallbackInfo ci) {
        if (!this.connection.isConnected()) {
            ci.cancel();
            return;
        }
        if (this.arclight$preLoginComplete) {
            return;
        }
        ci.cancel();
        if (!this.arclight$preLoginStarted) {
            // EasyAuth can set VERIFYING directly, bypassing both pre-login and startOfflineClientVerification.
            // Retry on a later tick: blocking here would deadlock synchronous pre-login listeners.
            this.arclight$preLoginStarted = true;
            var thread = bridge$newHandleThread("User Authenticator #" + UNIQUE_THREAD_ID.incrementAndGet(), () -> {
                try {
                    bridge$preLogin(gameProfile);
                } catch (Exception ex) {
                    disconnect(Component.translatable("multiplayer.disconnect.unverified_username"));
                    LOGGER.warn("Exception verifying {} ", gameProfile.name(), ex);
                }
            });
            thread.setUncaughtExceptionHandler(new DefaultUncaughtExceptionHandler(LOGGER));
            thread.start();
        }
    }

    @Redirect(method = "verifyLoginAndFinishConnectionSetup", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/players/PlayerList;canPlayerLogin(Ljava/net/SocketAddress;Lnet/minecraft/server/players/NameAndId;)Lnet/minecraft/network/chat/Component;"))
    private Component arclight$canLogin(PlayerList instance, SocketAddress socketAddress, net.minecraft.server.players.NameAndId nameAndId, GameProfile gameProfile) {
        if (this.player == null) {
            this.player = ((PlayerListBridge) instance).bridge$canPlayerLogin(socketAddress, gameProfile, (ServerLoginPacketListenerImpl) (Object) this);
        }
        return null;
    }

    @Inject(method = "verifyLoginAndFinishConnectionSetup", cancellable = true, at = @At(value = "INVOKE", shift = At.Shift.AFTER, target = "Lnet/minecraft/server/players/PlayerList;canPlayerLogin(Ljava/net/SocketAddress;Lnet/minecraft/server/players/NameAndId;)Lnet/minecraft/network/chat/Component;"))
    private void arclight$returnIfFail(GameProfile p_299507_, CallbackInfo ci) {
        if (this.player == null) {
            ci.cancel();
        } else {
            if (this.arclight$loginConnection().isAwaitingCookies() || ((CraftPlayer) this.player.bridge$getBukkitEntity()).isAwaitingCookies()) {
                ci.cancel();
            }
        }
    }

    @Redirect(method = "verifyLoginAndFinishConnectionSetup", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/players/PlayerList;disconnectAllPlayersWithProfile(Ljava/util/UUID;)Z"))
    private boolean arclight$skipKick(PlayerList instance, UUID profileId) {
        return this.isPlayerAlreadyInWorld(Objects.requireNonNull(this.resolvedUserProfile));
    }

    @Decorate(method = "handleLoginAcknowledgement", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/network/ServerLoginPacketListenerImpl;applyConnectionOptions(B)V"))
    private void arclight$mainThreadConfiguration(ServerLoginPacketListenerImpl listener, byte options,
                                                  @Local(ordinal = 0) ServerboundLoginAcknowledgedPacket packet) throws Throwable {
        org.apache.commons.lang3.Validate.validState(this.state == ServerLoginPacketListenerImpl.State.PROTOCOL_SWITCHING, "Unexpected login acknowledgement packet");
        if (!this.arclight$appliedCompression.getAndSet(true)) {
            DecorationOps.callsite().invoke(listener, options);
        }
        PacketUtils.ensureRunningOnSameThread(packet, (ServerLoginPacketListenerImpl & PacketProcessor.Handler) (Object) this, this.server.packetProcessor());
    }

    @Inject(method = "handleLoginAcknowledgement", locals = LocalCapture.CAPTURE_FAILHARD, at = @At(value = "INVOKE", target = "Lnet/minecraft/network/Connection;setupInboundProtocol(Lnet/minecraft/network/ProtocolInfo;Lnet/minecraft/network/PacketListener;)V"))
    private void arclight$setPlayer(ServerboundLoginAcknowledgedPacket p_298815_, CallbackInfo ci, CommonListenerCookie cookie, ServerConfigurationPacketListenerImpl listener) {
        ((ServerCommonPacketListenerImplBridge) listener).bridge$setPlayer(this.player);
    }

    @Inject(method = "handleCookieResponse", cancellable = true, at = @At("HEAD"))
    private void arclight$cookieResponse(ServerboundCookieResponsePacket packet, CallbackInfo ci) {
        PacketUtils.ensureRunningOnSameThread(packet, (ServerLoginPacketListenerImpl & PacketProcessor.Handler) (Object) this, this.server.packetProcessor());
        if (this.arclight$loginConnection().handleCookieResponse(packet)
            || (this.player != null && ((CraftPlayer) this.player.bridge$getBukkitEntity()).handleCookieResponse(packet))) {
            ci.cancel();
        }
    }

    // The native authenticator owns the session and must wait for the client's options acknowledgement.
    @WrapMethod(method = "applyConnectionEncryption")
    private void arclight$onlineLogin(GameProfile profile, SessionKeys keys, Operation<Void> original) {
        GameProfile accepted;
        try {
            accepted = this.arclight$checkPreLogin(profile);
        } catch (Exception ex) {
            disconnect(Component.translatable("multiplayer.disconnect.unverified_username"));
            LOGGER.warn("Exception verifying {} ", profile.name(), ex);
            return;
        }
        if (accepted != null) {
            this.arclight$preLoginComplete = true;
            original.call(accepted, keys);
        }
    }

    @Override
    public void bridge$preLogin(GameProfile gameProfile) throws Exception {
        GameProfile accepted = this.arclight$checkPreLogin(gameProfile);
        if (accepted != null) {
            LOGGER.info("UUID of player {} is {}", accepted.name(), accepted.id());
            this.startOfflineClientVerification(accepted);
            this.arclight$preLoginComplete = true;
        }
    }

    @Unique
    private @Nullable GameProfile arclight$checkPreLogin(GameProfile gameProfile) throws Exception {
        this.arclight$preLoginStarted = true;
        if (!this.connection.isConnected()) {
            return null;
        }
        if (this.velocityLoginMessageId == -1 && VelocitySupport.isEnabled()) {
            disconnect("This server requires you to connect with Velocity.");
            return null;
        }
        GameProfile accepted = this.callPlayerPreLoginEvents(gameProfile);
        if (accepted == null || !this.connection.isConnected()) {
            return null;
        }
        return accepted;
    }

    @Unique
    private PaperPlayerLoginConnection arclight$loginConnection() {
        return ConnectionLoginValidation.loginConnection(this.connection, (ServerLoginPacketListenerImpl) (Object) this);
    }

    private @Nullable GameProfile callPlayerPreLoginEvents(GameProfile profile) throws Exception {
        InetAddress address = ((InetSocketAddress) connection.getRemoteAddress()).getAddress();
        CraftServer craftServer = (CraftServer) Bukkit.getServer();
        var asyncEvent = new AsyncPlayerPreLoginEvent(profile.name(), address, this.connection.channel.remoteAddress(),
            profile.id(), this.transferred, CraftPlayerProfile.asBukkitCopy(profile),
            ((ConnectionBridge) this.connection).bridge$getHostname(), this.arclight$loginConnection());
        craftServer.getPluginManager().callEvent(asyncEvent);
        var updated = asyncEvent.getPlayerProfile();
        updated.complete(true);
        profile = CraftPlayerProfile.asAuthlibCopy(updated);
        if (PlayerPreLoginEvent.getHandlerList().getRegisteredListeners().length != 0) {
            PlayerPreLoginEvent event = new PlayerPreLoginEvent(profile.name(), address, profile.id());
            if (asyncEvent.getResult() != PlayerPreLoginEvent.Result.ALLOWED) {
                event.disallow(asyncEvent.getResult(), asyncEvent.kickMessage());
            }
            class SyncPreLogin extends Waitable<PlayerPreLoginEvent.Result> {

                @Override
                protected PlayerPreLoginEvent.Result evaluate() {
                    craftServer.getPluginManager().callEvent(event);
                    return event.getResult();
                }
            }
            Waitable<PlayerPreLoginEvent.Result> waitable = new SyncPreLogin();
            ((MinecraftServerBridge) server).bridge$queuedProcess(waitable);
            if (waitable.get() != PlayerPreLoginEvent.Result.ALLOWED) {
                disconnect(PaperAdventure.asVanilla(event.kickMessage()));
                return null;
            }
        } else if (asyncEvent.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) {
            disconnect(PaperAdventure.asVanilla(asyncEvent.kickMessage()));
            return null;
        }
        return profile;
    }

    /*
     * Forgified Fabric API (FFAPI) will actively record every custom query and awaits all responses
     * before we enter the configuration stage. Due to their powerful control on queries we must allow
     * them to at least have a glance on what they receive.
     * FFAPI selected its injection point at the HEAD of this method. Thus, we selected INVOKE disconnect
     * to ensure a defined injection order.
     * Due to lack of support on custom queries in Forge/NF, FFAPI aggressively deserialize all CustomQA
     * payload into its own kind; it is thus needed to take special care when processing the payload.
     * Fallback implementation will log a loud warning and try to serialize the custom payload to recreate
     * original answer data. This does not work for FFAPI since their payload is a buffer wrapper and has
     * consumed the buffer by the end of their handler.
     * See Forge/NF CustomQA deserialization & ArclightCustomQueryAnswerPayload.
     * See FFAPI compat impl for customQAData & onCustomQA.
     */
    @Inject(method = "handleCustomQueryPacket", cancellable = true, at = @At(value = "INVOKE", target = "Lnet/minecraft/server/network/ServerLoginPacketListenerImpl;disconnect(Lnet/minecraft/network/chat/Component;)V"))
    private void arclight$modernForwardReply(ServerboundCustomQueryAnswerPacket packet, CallbackInfo ci) {
        if (VelocitySupport.isEnabled() && this.velocityLoginMessageId != -1 && !this.arclight$preLoginStarted
            && packet.transactionId() == this.bridge$getVelocityLoginId()) {
            var payload = arclight$platform$customQAData(packet);
            if (payload == null) {
                this.bridge$disconnect("This server requires you to connect with Velocity.");
                ci.cancel();
                return;
            }
            var buf = payload.readNullable(r -> {
                int i = r.readableBytes();
                if (i >= 0 && i <= 1048576) {
                    return new FriendlyByteBuf(r.readBytes(i));
                } else {
                    throw new IllegalArgumentException("Payload may not be larger than 1048576 bytes");
                }
            });
            if (buf == null) {
                this.bridge$disconnect("This server requires you to connect with Velocity.");
                ci.cancel();
                return;
            }

            if (!VelocitySupport.checkIntegrity(buf)) {
                this.bridge$disconnect("Unable to verify player details");
                ci.cancel();
                return;
            }

            int version = buf.readVarInt();
            if (version > VelocitySupport.MAX_SUPPORTED_FORWARDING_VERSION) {
                throw new IllegalStateException("Unsupported forwarding version " + version + ", wanted upto " + VelocitySupport.MAX_SUPPORTED_FORWARDING_VERSION);
            }
            java.net.SocketAddress listening = this.connection.getRemoteAddress();
            int port = 0;
            if (listening instanceof java.net.InetSocketAddress) {
                port = ((java.net.InetSocketAddress) listening).getPort();
            }
            this.connection.address = new java.net.InetSocketAddress(VelocitySupport.readAddress(buf), port);
            this.resolvedUserProfile = VelocitySupport.createProfile(buf);
            this.arclight$preLoginStarted = true;

            // Proceed with login
            Util.backgroundExecutor().execute(() -> {
                try {
                    this.bridge$preLogin(this.resolvedUserProfile);
                } catch (Exception ex) {
                    disconnect(Component.translatable("multiplayer.disconnect.unverified_username"));
                    LOGGER.warn("Exception verifying {} ", this.resolvedUserProfile.name(), ex);
                }
            });
            this.arclight$platform$onCustomQA(packet);
            ci.cancel();
        }
    }

    @Override
    public boolean isTransferred() {
        return this.transferred;
    }

    @Override
    public ConnectionProtocol getProtocol() {
        return ConnectionProtocol.LOGIN;
    }

    @Override
    public void sendPacket(Packet<?> packet) {
        this.connection.send(packet);
    }

    @Override
    public void kickPlayer(Component component) {
        disconnect(component);
    }
}
