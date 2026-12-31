package io.izzel.arclight.common.mixin.core.server.network;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.izzel.arclight.common.bridge.core.world.entity.player.PlayerBridge;
import io.izzel.arclight.common.bridge.core.server.level.ServerPlayerBridge;
import io.izzel.arclight.common.bridge.core.world.inventory.AbstractContainerMenuBridge;
import io.izzel.arclight.common.bridge.core.server.network.ServerGamePacketListenerImplBridge;
import io.izzel.arclight.common.bridge.core.network.play.TimestampedPacket;
import io.izzel.arclight.common.bridge.core.server.MinecraftServerBridge;
import io.izzel.arclight.common.bridge.core.server.level.ServerPlayerGameModeBridge;
import io.izzel.arclight.common.bridge.core.server.players.PlayerListBridge;
import io.izzel.arclight.common.mod.ArclightConstants;
import io.izzel.arclight.common.mod.server.ArclightServer;
import io.izzel.arclight.common.mod.util.thread.RunnableInPlace;
import io.izzel.arclight.common.mod.util.ArclightCaptures;
import io.izzel.arclight.mixin.Decorate;
import io.izzel.arclight.mixin.DecorationOps;
import io.izzel.arclight.mixin.Local;
import io.papermc.paper.adventure.ChatProcessor;
import io.papermc.paper.configuration.GlobalConfiguration;
import io.papermc.paper.connection.PaperPlayerGameConnection;
import io.papermc.paper.connection.PlayerGameConnection;
import it.unimi.dsi.fastutil.ints.Int2ObjectMaps;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSigningContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.ParseBox;
import net.minecraft.core.BlockPos;
import net.minecraft.core.PositionAndRotation;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.Connection;
import net.minecraft.network.DisconnectionDetails;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.LastSeenMessages;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.network.chat.SignableCommand;
import net.minecraft.network.chat.SignedMessageChain;
import net.minecraft.network.protocol.PacketUtils;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.network.protocol.game.ClientboundMoveVehiclePacket;
import net.minecraft.network.protocol.game.ClientboundSetHeldSlotPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.network.protocol.game.ServerboundAcceptTeleportationPacket;
import net.minecraft.network.protocol.game.ServerboundChatCommandSignedPacket;
import net.minecraft.network.protocol.game.ServerboundChatPacket;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.network.protocol.game.ServerboundContainerButtonClickPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.network.protocol.game.ServerboundEditBookPacket;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundMoveVehiclePacket;
import net.minecraft.network.protocol.game.ServerboundPlaceRecipePacket;
import net.minecraft.network.protocol.game.ServerboundPlayerAbilitiesPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundRecipeBookChangeSettingsPacket;
import net.minecraft.network.protocol.game.ServerboundSelectTradePacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ServerboundSetCreativeModeSlotPacket;
import net.minecraft.network.protocol.game.ServerboundSignUpdatePacket;
import net.minecraft.network.protocol.game.ServerboundPunchPacket;
import net.minecraft.network.protocol.game.ServerboundTeleportToEntityPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.Filterable;
import net.minecraft.server.network.FilteredText;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.server.players.PlayerList;
import net.minecraft.util.FutureChain;
import net.minecraft.util.Mth;
import net.minecraft.util.TickThrottler;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PositionMoveRotation;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.player.ChatVisiblity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.RecipeBookMenu;
import net.minecraft.world.item.crafting.RecipeHolder;
import io.izzel.arclight.common.bridge.core.world.item.crafting.RecipeHolderBridge;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.PiercingWeapon;
import net.minecraft.world.item.component.WritableBookContent;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.craftbukkit.util.CraftLocation;
import org.bukkit.command.CommandException;
import org.bukkit.craftbukkit.entity.CraftEntity;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.craftbukkit.event.CraftEventFactory;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.bukkit.craftbukkit.inventory.CraftItemType;
import org.bukkit.craftbukkit.util.CraftChatMessage;
import org.bukkit.craftbukkit.util.CraftNamespacedKey;
import org.bukkit.craftbukkit.util.LazyPlayerSet;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryCreativeEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.inventory.SmithItemEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerToggleFlightEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.event.player.PlayerToggleSprintEvent;
import org.bukkit.inventory.CraftingInventory;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.SmithingInventory;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

import java.net.SocketAddress;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin extends ServerCommonPacketListenerImplMixin implements ServerGamePacketListenerImplBridge {

    @Decorate(method = "handleSetGameRule(Lnet/minecraft/network/protocol/game/ServerboundSetGameRulePacket;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/server/permissions/PermissionSet;hasPermission(Lnet/minecraft/server/permissions/Permission;)Z"),
        require = 1, allow = 1)
    private boolean arclight$gameRuleMenuPermission(net.minecraft.server.permissions.PermissionSet permissions,
                                                   net.minecraft.server.permissions.Permission permission) throws Throwable {
        return (boolean) DecorationOps.callsite().invoke(permissions, permission)
            || ((ServerPlayerBridge) this.player).bridge$getBukkitEntity().hasPermission("minecraft.command.gamerule");
    }

    @Decorate(method = "lambda$setGameRuleValue$0(Lnet/minecraft/world/level/gamerules/GameRules;Lnet/minecraft/world/level/gamerules/GameRule;Ljava/lang/Object;)V",
        inject = true, at = @At("HEAD"), require = 1, allow = 1)
    private <T> void arclight$worldGameRuleChange(GameRules rules, net.minecraft.world.level.gamerules.GameRule<T> rule,
                                               T parsedValue) throws Throwable {
        // This lambda runs only after native deserialization succeeds. Keep the resulting
        // value in its parameter so the native operator broadcast uses edits or the old
        // value on veto, exactly like Paper's handleGameRuleSet replacement.
        parsedValue = CraftEventFactory.handleGameRuleSet(rule, parsedValue, this.player.level(),
            ((ServerPlayerBridge) this.player).bridge$getBukkitEntity()).value();
        DecorationOps.blackhole().invoke(parsedValue);
    }

    @com.llamalad7.mixinextras.injector.WrapWithCondition(
        method = "lambda$setGameRuleValue$0(Lnet/minecraft/world/level/gamerules/GameRules;Lnet/minecraft/world/level/gamerules/GameRule;Ljava/lang/Object;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/gamerules/GameRules;set(Lnet/minecraft/world/level/gamerules/GameRule;Ljava/lang/Object;Lnet/minecraft/server/MinecraftServer;)V"),
        require = 1, allow = 1)
    private <T> boolean arclight$alreadyAppliedWorldGameRule(GameRules rules, net.minecraft.world.level.gamerules.GameRule<T> rule,
                                                          T parsedValue, MinecraftServer server) {
        // handleGameRuleSet owns the accepted per-world write; never replay the global
        // setter after it, especially not after cancellation.
        return false;
    }

    // @formatter:off
    @Shadow public ServerPlayer player;
    @Shadow private Entity lastVehicle;
    @Shadow private double vehicleFirstGoodX;
    @Shadow private double vehicleFirstGoodY;
    @Shadow private double vehicleFirstGoodZ;
    @Shadow private double vehicleLastGoodX;
    @Shadow private double vehicleLastGoodY;
    @Shadow private double vehicleLastGoodZ;
    @Shadow private boolean clientVehicleIsFloating;
    @Shadow private int receivedMovePacketCount;
    @Shadow private int knownMovePacketCount;
    @Shadow private Vec3 awaitingPositionFromClient;
    @Shadow private int tickCount;
    @Shadow private boolean receivedPositionThisTick;
    @Shadow public abstract boolean hasClientLoaded();
    @Shadow protected abstract void handlePlayerKnownMovement(Vec3 movement);
    @Shadow protected abstract void forceSendPlayerSupportBlocks();
    @Shadow public abstract void resetPosition();
    @Shadow public abstract void teleport(double x, double y, double z, float yaw, float pitch);
    @Shadow private double firstGoodX;
    @Shadow private double firstGoodY;
    @Shadow private double firstGoodZ;
    @Shadow @Final private static Logger LOGGER;
    @Shadow @Final private static int ATTACK_INDICATOR_TOLERANCE_TICKS;
    @Shadow private boolean waitingForSwitchToConfig;
    @Shadow private double lastGoodX;
    @Shadow private double lastGoodY;
    @Shadow private double lastGoodZ;
    @Shadow private boolean clientIsFloating;
    @Shadow private int awaitingTeleport;
    @Shadow @Final private TickThrottler dropSpamThrottler;
    @Shadow protected abstract boolean noBlocksAround(Entity p_241162_1_);
    @Shadow protected abstract boolean shouldCheckPlayerMovement(boolean isFallFlying);
    @Shadow private static double clampHorizontal(double p_143610_) { return 0; }
    @Shadow private static double clampVertical(double p_143654_) { return 0; }
    @Shadow private static boolean containsInvalidValues(double p_143664_, double p_143665_, double p_143666_, float p_143667_, float p_143668_) { return false; }
    @Shadow @Final @Mutable private FutureChain chatMessageChain;
    @Shadow public abstract void ackBlockChangesUpTo(int p_215202_);
    @Shadow private static boolean isChatMessageIllegal(String p_215215_) { return false; }
    @Shadow protected abstract CompletableFuture<FilteredText> filterTextPacket(String p_243213_);
    @Shadow protected abstract ParseBox.Result parseCommand(String command);
    @Shadow protected abstract void detectChatRateSpam();
    @Shadow protected abstract PlayerChatMessage getSignedMessage(ServerboundChatPacket p_251061_, LastSeenMessages p_250566_) throws SignedMessageChain.DecodeException;
    @Shadow protected abstract void handleMessageDecodeFailure(SignedMessageChain.DecodeException p_252068_);
    @Shadow protected abstract boolean isEntityCollidingWithAnythingNew(LevelReader p_289008_, Entity p_289009_, AABB p_288986_, double p_288990_, double p_288991_, double p_288967_);
    @Shadow protected abstract boolean updateAwaitingTeleport();
    @Shadow protected abstract Filterable<String> filterableFromOutgoing(FilteredText filteredText);
    @Shadow protected abstract Optional<LastSeenMessages> unpackAndApplyLastSeen(LastSeenMessages.Update update);
    @Shadow protected abstract void tryHandleChat(String string, boolean bypassHiddenChat, Runnable runnable);
    @Shadow protected abstract Map<String, PlayerChatMessage> collectSignedArguments(ServerboundChatCommandSignedPacket serverboundChatCommandSignedPacket, SignableCommand<?> signableCommand, LastSeenMessages lastSeenMessages) throws SignedMessageChain.DecodeException;
    @Shadow public abstract void sendDisguisedChatMessage(Component component, ChatType.Bound bound);
    @Shadow public abstract void teleport(PositionMoveRotation positionMoveRotation, Set<Relative> set);
    @Shadow public abstract void handleContainerClose(ServerboundContainerClosePacket packet);
    // @formatter:on

    private static final int SURVIVAL_PLACE_DISTANCE_SQUARED = 6 * 6;
    private static final int CREATIVE_PLACE_DISTANCE_SQUARED = 7 * 7;
    private int allowedPlayerTicks;
    private int dropCount;
    private int lastTick;
    private volatile int lastBookTick;
    private int lastDropTick;

    private double lastPosX;
    private double lastPosY;
    private double lastPosZ;
    private float lastPitch;
    private float lastYaw;
    private boolean justTeleported;
    private boolean hasMoved;

    public PaperPlayerGameConnection playerGameConnection;

    @Override
    public PlayerGameConnection bridge$getGameConnection() {
        return this.playerGameConnection;
    }

    @Inject(method = "<init>(Lnet/minecraft/server/MinecraftServer;Lnet/minecraft/network/Connection;Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/server/network/CommonListenerCookie;)V",
        at = @At("RETURN"), require = 1, expect = 1, allow = 1)
    private void arclight$init(MinecraftServer server, Connection networkManagerIn, ServerPlayer playerIn, CommonListenerCookie cookie, CallbackInfo ci) {
        allowedPlayerTicks = 1;
        dropCount = 0;
        lastPosX = Double.MAX_VALUE;
        lastPosY = Double.MAX_VALUE;
        lastPosZ = Double.MAX_VALUE;
        lastPitch = Float.MAX_VALUE;
        lastYaw = Float.MAX_VALUE;
        justTeleported = false;
        this.chatMessageChain = new FutureChain(ArclightServer.getChatExecutor());
        bridge$setPlayer(playerIn);
        this.playerGameConnection = new PaperPlayerGameConnection((ServerGamePacketListenerImpl) (Object) this);
    }

    @Inject(method = "onDisconnect", cancellable = true, at = @At("HEAD"))
    private void arclight$returnIfProcessed(DisconnectionDetails disconnectionDetails, CallbackInfo ci) {
        if (processedDisconnect) {
            ci.cancel();
        } else {
            processedDisconnect = true;
        }
    }

    @Override
    public boolean bridge$isReconfiguring() {
        return this.waitingForSwitchToConfig;
    }

    @Redirect(method = "removePlayerFromWorld", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/players/PlayerList;broadcastSystemMessage(Lnet/minecraft/network/chat/Component;Z)V"))
    public void arclight$captureQuit(PlayerList instance, Component p_240618_, boolean p_240644_) {
        // do nothing
    }

    @Inject(method = "removePlayerFromWorld", at = @At(value = "INVOKE", shift = At.Shift.AFTER, target = "Lnet/minecraft/server/players/PlayerList;remove(Lnet/minecraft/server/level/ServerPlayer;)V"))
    public void arclight$processQuit(CallbackInfo ci) {
        String quitMessage = ArclightCaptures.getQuitMessage();
        if (quitMessage != null && quitMessage.length() > 0) {
            ((PlayerListBridge) this.server.getPlayerList()).bridge$sendMessage(CraftChatMessage.fromString(quitMessage));
        }
    }

    /**
     * @author IzzelAliz
     * @reason
     */
    @Overwrite
    public void handleMoveVehicle(final ServerboundMoveVehiclePacket packetplayinvehiclemove) {
        PacketUtils.ensureRunningOnSameThread(packetplayinvehiclemove, (ServerGamePacketListenerImpl) (Object) this, this.player.level());
        if (containsInvalidValues(packetplayinvehiclemove.movingTo().position().x, packetplayinvehiclemove.movingTo().position().y, packetplayinvehiclemove.movingTo().position().z, packetplayinvehiclemove.movingTo().yRot(), packetplayinvehiclemove.movingTo().xRot())) {
            this.bridge$disconnect(Component.translatable("multiplayer.disconnect.invalid_vehicle_movement"), org.bukkit.event.player.PlayerKickEvent.Cause.INVALID_VEHICLE_MOVEMENT);
        } else if (!this.updateAwaitingTeleport() && this.hasClientLoaded()) {
            Entity entity = this.player.getRootVehicle();
            if (entity != this.player && entity.getControllingPassenger() == this.player && entity == this.lastVehicle) {
                ServerLevel worldserver = this.player.level();

                double d0 = entity.getX();
                double d2 = entity.getY();
                double d3 = entity.getZ();
                double d4 = packetplayinvehiclemove.movingTo().position().x;
                double d5 = packetplayinvehiclemove.movingTo().position().y;
                double d6 = packetplayinvehiclemove.movingTo().position().z;
                float f = packetplayinvehiclemove.movingTo().yRot();
                float f2 = packetplayinvehiclemove.movingTo().xRot();
                double d7 = d4 - this.vehicleFirstGoodX;
                double d8 = d5 - this.vehicleFirstGoodY;
                double d9 = d6 - this.vehicleFirstGoodZ;
                double d10 = entity.getDeltaMovement().lengthSqr();

                // Down shift to support ServerCore injecting into lengthSqr.
                // They are capturing the above 11 fp numbers (d0-d9, f, f2).
                // mixin can't distinguish between ours and original ones.
                // Perhaps due to we have 2 floats that's similar to above.
                // Mixin plz, allow overlapping possible captures!
                // CraftBukkit - store current player position
                double prevX = player.getX();
                double prevY = player.getY();
                double prevZ = player.getZ();
                float prevYaw = player.getYRot();
                float prevPitch = player.getXRot();
                // CraftBukkit end

                double singleMoveDist = Math.max(Mth.lengthSquared(d4 - d0, d5 - d2, d6 - d3),
                    Mth.lengthSquared(d4 - this.vehicleLastGoodX, d5 - this.vehicleLastGoodY, d6 - this.vehicleLastGoodZ)) - 1.0;
                double d11 = Math.max(d7 * d7 + d8 * d8 + d9 * d9, singleMoveDist);
                this.allowedPlayerTicks += (int) (System.currentTimeMillis() / 50L - this.lastTick);
                this.allowedPlayerTicks = Math.max(this.allowedPlayerTicks, 1);
                this.lastTick = (int) (System.currentTimeMillis() / 50L);
                ++this.receivedMovePacketCount;
                int i = this.receivedMovePacketCount - this.knownMovePacketCount;
                if (i > Math.max(this.allowedPlayerTicks, 5)) {
                    LOGGER.debug(this.player.getScoreboardName() + " is sending move packets too frequently (" + i + " packets since last tick)");
                    i = 1;
                }
                if (d11 > 0.0) {
                    --this.allowedPlayerTicks;
                } else {
                    this.allowedPlayerTicks = 20;
                }
                double speed;
                if (this.player.getAbilities().flying) {
                    speed = this.player.getAbilities().flyingSpeed * 20.0f;
                } else {
                    speed = this.player.getAbilities().walkingSpeed * 10.0f;
                }
                speed *= 2.0;
                double multiplier = GlobalConfiguration.get().anticheat.movedTooQuicklyMultiplier;
                if ((d11 - d10 > Math.max(100.0, Mth.square(multiplier * i * speed))
                    || singleMoveDist - d10 > Math.max(100.0, Mth.square(multiplier * Math.min(i, 5) * speed)))
                    && !this.isSingleplayerOwner()) {
                    LOGGER.warn("{} (vehicle of {}) moved too quickly! {},{},{}", entity.getName().getString(), this.player.getName().getString(), d7, d8, d9);
                    this.send(new ClientboundMoveVehiclePacket(PositionAndRotation.of(entity.position(), entity.getYRot(), entity.getXRot())));
                    return;
                }
                AABB oldAABB = entity.getBoundingBox();
                boolean flag = worldserver.noCollision(entity, oldAABB.deflate(0.0625));
                d7 = d4 - this.vehicleLastGoodX;
                d8 = d5 - this.vehicleLastGoodY - 1.0E-6;
                d9 = d6 - this.vehicleLastGoodZ;
                boolean flag1 = entity.verticalCollisionBelow;

                if (entity instanceof LivingEntity entityliving) {
                    if (entityliving.onClimbable()) {
                        entityliving.resetFallDistance();
                    }
                }

                entity.move(MoverType.PLAYER, new Vec3(d7, d8, d9));
                double d12 = d8;
                d7 = d4 - entity.getX();
                d8 = d5 - entity.getY();
                if (d8 > -0.5 || d8 < 0.5) {
                    d8 = 0.0;
                }
                d9 = d6 - entity.getZ();
                d11 = d7 * d7 + d8 * d8 + d9 * d9;
                boolean flag2 = false;
                if (d11 > GlobalConfiguration.get().anticheat.movedWronglyThreshold) {
                    flag2 = true;
                    LOGGER.warn("{} (vehicle of {}) moved wrongly! {}", entity.getName().getString(), this.player.getName().getString(), Math.sqrt(d11));
                }
                // Keep the native pre-snap collision call here for Unbound (https://github.com/IzzelAliz/Arclight/issues/2197).
                boolean movementRejected = (flag && flag2)
                    || this.isEntityCollidingWithAnythingNew(worldserver, entity, oldAABB, d4, d5, d6);
                Location curPos = this.getCraftPlayer().getLocation();
                entity.snapTo(d4, d5, d6, f, f2);
                this.player.snapTo(d4, d5, d6, this.player.getYRot(), this.player.getXRot());
                boolean flag3 = worldserver.noCollision(entity, entity.getBoundingBox().deflate(0.0625));
                if (movementRejected || (flag && !flag3)) {
                    entity.snapTo(d0, d2, d3, f, f2);
                    this.player.snapTo(d0, d2, d3, this.player.getYRot(), this.player.getXRot());
                    this.send(new ClientboundMoveVehiclePacket(PositionAndRotation.of(entity.position(), entity.getYRot(), entity.getXRot())));
                    entity.removeLatestMovementRecording();
                    return;
                }
                Player player = this.getCraftPlayer();
                if (!hasMoved) {
                    this.lastPosX = prevX;
                    this.lastPosY = prevY;
                    this.lastPosZ = prevZ;
                    this.lastYaw = prevYaw;
                    this.lastPitch = prevPitch;
                    this.hasMoved = true;
                }
                Location from = new Location(player.getWorld(), this.lastPosX, this.lastPosY, this.lastPosZ, this.lastYaw, this.lastPitch);
                Location to = player.getLocation().clone();
                to.setX(packetplayinvehiclemove.movingTo().position().x);
                to.setY(packetplayinvehiclemove.movingTo().position().y);
                to.setZ(packetplayinvehiclemove.movingTo().position().z);
                to.setYaw(packetplayinvehiclemove.movingTo().yRot());
                to.setPitch(packetplayinvehiclemove.movingTo().xRot());
                double delta = Math.pow(this.lastPosX - to.getX(), 2.0) + Math.pow(this.lastPosY - to.getY(), 2.0) + Math.pow(this.lastPosZ - to.getZ(), 2.0);
                float deltaAngle = Math.abs(this.lastYaw - to.getYaw()) + Math.abs(this.lastPitch - to.getPitch());
                if ((delta > 0.00390625 || deltaAngle > 10.0f) && !((ServerPlayerBridge) this.player).bridge$isMovementBlocked()) {
                    this.lastPosX = to.getX();
                    this.lastPosY = to.getY();
                    this.lastPosZ = to.getZ();
                    this.lastYaw = to.getYaw();
                    this.lastPitch = to.getPitch();
                    Location oldTo = to.clone();
                    PlayerMoveEvent event = new PlayerMoveEvent(player, from, to);
                    this.cserver.getPluginManager().callEvent(event);
                    if (event.isCancelled()) {
                        this.bridge$teleport(from);
                        return;
                    }
                    if (!oldTo.equals(event.getTo()) && !event.isCancelled()) {
                        ((ServerPlayerBridge) this.player).bridge$getBukkitEntity().teleport(event.getTo(), PlayerTeleportEvent.TeleportCause.PLUGIN);
                        return;
                    }
                    if (!from.equals(this.getCraftPlayer().getLocation()) && this.justTeleported) {
                        this.justTeleported = false;
                        return;
                    }
                }
                this.player.level().getChunkSource().move(this.player);
                Vec3 vec3d = new Vec3(entity.getX() - d0, entity.getY() - d2, entity.getZ() - d3);
                this.handlePlayerKnownMovement(vec3d);
                entity.setOnGroundWithMovement(packetplayinvehiclemove.onGround(), vec3d);
                // Unbound also wraps the native fall check on accepted vehicle movement.
                entity.updateFallDistanceAndCheckFallDamageForClientControlledEntity(vec3d, packetplayinvehiclemove.onGround());
                this.player.checkMovementStatistics(vec3d.x, vec3d.y, vec3d.z);
                this.clientVehicleIsFloating = d11 >= -0.03125D && !flag1 && !this.server.allowFlight()
                    && !entity.isFlyingVehicle() && !entity.isNoGravity() && this.noBlocksAround(entity);
                this.vehicleLastGoodX = entity.getX();
                this.vehicleLastGoodY = entity.getY();
                this.vehicleLastGoodZ = entity.getZ();
            }
        }
    }

    @Inject(method = "handleAcceptTeleportPacket",
        at = @At(value = "FIELD", opcode = org.objectweb.asm.Opcodes.PUTFIELD, shift = At.Shift.AFTER, target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;awaitingPositionFromClient:Lnet/minecraft/world/phys/Vec3;"),
        slice = @Slice(from = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;hasChangedDimension()V")))
    private void arclight$updateLoc(ServerboundAcceptTeleportationPacket packetIn, CallbackInfo ci) {
        if (this.tickCount == 0) {
            this.resetPosition();
        }
        if (((ServerPlayerBridge) this.player).bridge$isValid()) {
            this.player.level().getChunkSource().move(this.player);
        }
    }

    @Inject(method = "handleAcceptTeleportPacket", cancellable = true, at = @At(value = "FIELD", target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;awaitingTeleport:I"))
    private void arclight$confirm(ServerboundAcceptTeleportationPacket packetIn, CallbackInfo ci) {
        if (this.awaitingPositionFromClient == null) {
            ci.cancel();
        }
    }

    @Inject(method = "handleSelectTrade", cancellable = true, locals = LocalCapture.CAPTURE_FAILHARD, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/MerchantMenu;setSelectionHint(I)V"))
    private void arclight$tradeSelect(ServerboundSelectTradePacket serverboundSelectTradePacket, CallbackInfo ci, int i) {
        var event = CraftEventFactory.callTradeSelectEvent(i, (MerchantMenu) this.player.containerMenu);
        if (event.isCancelled()) {
            ((ServerPlayerBridge) this.player).bridge$getBukkitEntity().updateInventory();
            ci.cancel();
        }
    }

    @Inject(method = "handleEditBook", at = @At("HEAD"))
    private void arclight$editBookSpam(ServerboundEditBookPacket packetIn, CallbackInfo ci) {
        if (this.lastBookTick == 0) {
            this.lastBookTick = ArclightConstants.currentTick - 20;
        }
        if (this.lastBookTick + 20 > ArclightConstants.currentTick) {
            this.bridge$disconnect("Book edited too quickly!");
            return;
        }
        this.lastBookTick = ArclightConstants.currentTick;
    }

    /**
     * @author IzzelAliz
     * @reason
     */
    @Overwrite
    private void updateBookContents(List<FilteredText> list, int slot) {
        ItemStack handItem = this.player.getInventory().getItem(slot);
        ItemStack itemStack = handItem.copy();
        if (itemStack.is(Items.WRITABLE_BOOK)) {
            List<Filterable<String>> list2 = list.stream().map(this::filterableFromOutgoing).toList();
            itemStack.set(DataComponents.WRITABLE_BOOK_CONTENT, new WritableBookContent(list2));
            CraftEventFactory.handleEditBookEvent(player, slot, handItem, itemStack); // CraftBukkit
        }
    }

    @Decorate(method = "signBook", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Inventory;setItem(ILnet/minecraft/world/item/ItemStack;)V"))
    private void arclight$editBookEvent(Inventory instance, int i, ItemStack stack, FilteredText text, List<FilteredText> list, int slot, @Local(ordinal = 0) ItemStack handStack) throws Throwable {
        CraftEventFactory.handleEditBookEvent(player, i, handStack, stack);
        DecorationOps.callsite().invoke(instance, i, handStack);
    }

    // Support imfast changing moved wrongly threshold in ATM10
    @SuppressWarnings("SameParameterValue")
    private double arclight$selectMovedWronglyThreshold(double raw) {
        double configured = GlobalConfiguration.get().anticheat.movedWronglyThreshold;
        return raw != 0.0625 ? Math.max(raw, configured) : configured;
    }

    /**
     * @author IzzelAliz
     * @reason
     */
    @Overwrite
    public void handleMovePlayer(ServerboundMovePlayerPacket packetplayinflying) {
        PacketUtils.ensureRunningOnSameThread(packetplayinflying, (ServerGamePacketListenerImpl) (Object) this, this.player.level());
        if (containsInvalidValues(packetplayinflying.getX(0.0D), packetplayinflying.getY(0.0D), packetplayinflying.getZ(0.0D), packetplayinflying.getYRot(0.0F), packetplayinflying.getXRot(0.0F))) {
            this.bridge$disconnect(Component.translatable("multiplayer.disconnect.invalid_player_movement"), org.bukkit.event.player.PlayerKickEvent.Cause.INVALID_PLAYER_MOVEMENT);
        } else {
            if (packetplayinflying.hasPosition()) {
                if (this.receivedPositionThisTick) {
                    this.bridge$disconnect(Component.translatable("multiplayer.disconnect.invalid_player_movement"), org.bukkit.event.player.PlayerKickEvent.Cause.INVALID_PLAYER_MOVEMENT);
                    return;
                }
                this.receivedPositionThisTick = true;
            }
            ServerLevel worldserver = this.player.level();
            if (!this.player.wonGame && !((ServerPlayerBridge) this.player).bridge$isMovementBlocked()) {
                if (this.tickCount == 0) {
                    this.resetPosition();
                }
                if (!this.hasClientLoaded()) {
                    return;
                }
                if (this.updateAwaitingTeleport()) {
                    this.player.absSnapRotationTo(Mth.wrapDegrees(packetplayinflying.getYRot(this.player.getYRot())),
                        Mth.wrapDegrees(packetplayinflying.getXRot(this.player.getXRot())));
                } else {
                    double d0 = clampHorizontal(packetplayinflying.getX(this.player.getX()));
                    double d1 = clampVertical(packetplayinflying.getY(this.player.getY()));
                    double d2 = clampHorizontal(packetplayinflying.getZ(this.player.getZ()));
                    float f = Mth.wrapDegrees(packetplayinflying.getYRot(this.player.getYRot()));
                    float f1 = Mth.wrapDegrees(packetplayinflying.getXRot(this.player.getXRot()));

                    if (this.player.isPassenger()) {
                        this.player.snapTo(this.player.getX(), this.player.getY(), this.player.getZ(), f, f1);
                        this.player.level().getChunkSource().move(this.player);
                        this.allowedPlayerTicks = 20; // CraftBukkit
                    } else {
                        double d3 = this.player.getX();
                        double d4 = this.player.getY();
                        double d5 = this.player.getZ();
                        // This is not in ServerGamePacketListenerImpl.
                        // It is unused, then why it's here?
                        // double d6 = this.player.getY();
                        double d7 = d0 - this.firstGoodX;
                        double d8 = d1 - this.firstGoodY;
                        double d9 = d2 - this.firstGoodZ;
                        double d10 = this.player.getDeltaMovement().lengthSqr();
                        double singleMoveDist = Math.max(Mth.lengthSquared(d0 - d3, d1 - d4, d2 - d5),
                            Mth.lengthSquared(d0 - this.lastGoodX, d1 - this.lastGoodY, d2 - this.lastGoodZ)) - 1.0;
                        double d11 = Math.max(d7 * d7 + d8 * d8 + d9 * d9, singleMoveDist);

                        // Down shift to support ServerCore injecting into lengthSqr.
                        // They are capturing the above 8 fp numbers (d0-d5, f, f1).
                        // mixin can't distinguish between ours and original ones.
                        // CraftBukkit - Make sure the move is valid but then reset it for plugins to modify
                        double prevX = player.getX();
                        double prevY = player.getY();
                        double prevZ = player.getZ();
                        float prevYaw = player.getYRot();
                        float prevPitch = player.getXRot();
                        // CraftBukkit end
                        // Below is isSleeping() which can be another injection point.
                        // Mixin plz, allow overlapping possible captures!

                        if (this.player.isSleeping()) {
                            if (d11 > 1.0D) {
                                this.teleport(this.player.getX(), this.player.getY(), this.player.getZ(), f, f1);
                            }

                        } else {
                            boolean fallFlying = this.player.isFallFlying();
                            if (worldserver.tickRateManager().runsNormally()) {
                                ++this.receivedMovePacketCount;
                                int i = this.receivedMovePacketCount - this.knownMovePacketCount;

                                // CraftBukkit start - handle custom speeds and skipped ticks
                                this.allowedPlayerTicks += (System.currentTimeMillis() / 50) - this.lastTick;
                                this.allowedPlayerTicks = Math.max(this.allowedPlayerTicks, 1);
                                this.lastTick = (int) (System.currentTimeMillis() / 50);

                                if (i > Math.max(this.allowedPlayerTicks, 5)) {
                                    LOGGER.debug("{} is sending move packets too frequently ({} packets since last tick)", this.player.getName().getString(), i);
                                    i = 1;
                                }

                                if (packetplayinflying.hasRot || d11 > 0) {
                                    allowedPlayerTicks -= 1;
                                } else {
                                    allowedPlayerTicks = 20;
                                }
                                double speed;
                                if (player.getAbilities().flying) {
                                    speed = player.getAbilities().flyingSpeed * 20f;
                                } else {
                                    speed = player.getAbilities().walkingSpeed * 10f;
                                }

                                if (((io.izzel.arclight.common.bridge.core.world.level.WorldBridge) worldserver).bridge$paperConfig().chunks.preventMovingIntoUnloadedChunks
                                    && (this.player.getX() != d0 || this.player.getZ() != d2)
                                    && !arclight$areChunksLoadedForMove(worldserver,
                                        this.player.getBoundingBox().expandTowards(new Vec3(d0, d1, d2).subtract(this.player.position())))) {
                                    var failMove = this.bridge$fireFailMove(io.papermc.paper.event.player.PlayerFailMoveEvent.FailReason.MOVED_INTO_UNLOADED_CHUNK,
                                        d0, d1, d2, f, f1, false);
                                    if (!failMove.isAllowed()) {
                                        this.bridge$internalTeleport(PositionMoveRotation.of(this.player), Collections.emptySet());
                                        return;
                                    }
                                }

                                if (this.shouldCheckPlayerMovement(this.player.isFallFlying())) {
                                    float f2 = this.player.isFallFlying() ? 300.0F : 100.0F;

                                    double multiplier = GlobalConfiguration.get().anticheat.movedTooQuicklyMultiplier;
                                    if ((d11 - d10 > Math.max(f2, Mth.square(multiplier * i * speed))
                                        || singleMoveDist - d10 > Math.max(f2, Mth.square(multiplier * Math.min(i, 5) * speed)))
                                        && !this.isSingleplayerOwner()) {
                                        // CraftBukkit end
                                        var failMove = this.bridge$fireFailMove(io.papermc.paper.event.player.PlayerFailMoveEvent.FailReason.MOVED_TOO_QUICKLY,
                                            d0, d1, d2, f, f1, true);
                                        if (!failMove.isAllowed()) {
                                            if (failMove.getLogWarning()) {
                                                LOGGER.warn("{} moved too quickly! {},{},{}", this.player.getName().getString(), d7, d8, d9);
                                            }
                                            this.teleport(this.player.getX(), this.player.getY(), this.player.getZ(), this.player.getYRot(), this.player.getXRot());
                                            return;
                                        }
                                    }
                                }
                            }

                            AABB axisalignedbb = this.player.getBoundingBox();

                            d7 = d0 - this.lastGoodX;
                            d8 = d1 - this.lastGoodY;
                            d9 = d2 - this.lastGoodZ;
                            boolean flag = d8 > 0.0D;

                            if (this.player.onGround() && !packetplayinflying.isOnGround() && flag) {
                                this.player.jumpFromGround();
                            }

                            boolean playerStandsOnSomething = this.player.verticalCollisionBelow;
                            this.player.move(MoverType.PLAYER, new Vec3(d7, d8, d9));
                            this.player.onGround = packetplayinflying.isOnGround();
                            if (this.awaitingPositionFromClient != null) {
                                return;
                            }
                            if (packetplayinflying.isOnGround() && !playerStandsOnSomething) {
                                this.forceSendPlayerSupportBlocks();
                            }
                            double d12 = d8;

                            d7 = d0 - this.player.getX();
                            d8 = d1 - this.player.getY();
                            if (d8 > -0.5D || d8 < 0.5D) {
                                d8 = 0.0D;
                            }

                            d9 = d2 - this.player.getZ();
                            d11 = d7 * d7 + d8 * d8 + d9 * d9;
                            boolean flag1 = false;

                            // Support imfast changing moved wrongly threshold constant (0.0625) in ATM10
                            if (!this.player.isChangingDimension() && d11 > arclight$selectMovedWronglyThreshold(0.0625) && !this.player.isSleeping() && !this.player.gameMode.isCreative() && this.player.gameMode.getGameModeForPlayer() != GameType.SPECTATOR) { // Spigot
                                var failMove = this.bridge$fireFailMove(io.papermc.paper.event.player.PlayerFailMoveEvent.FailReason.MOVED_WRONGLY,
                                    d0, d1, d2, f, f1, true);
                                if (!failMove.isAllowed()) {
                                    flag1 = true;
                                    if (failMove.getLogWarning()) {
                                        LOGGER.warn("{} moved wrongly!", this.player.getName().getString());
                                    }
                                }
                            }

                            boolean movementRejected = !this.player.noPhysics && !this.player.isSleeping() && (flag1 && worldserver.noCollision(this.player, axisalignedbb) || this.isEntityCollidingWithAnythingNew(worldserver, this.player, axisalignedbb, d0, d1, d2));
                            if (movementRejected && this.bridge$fireFailMove(io.papermc.paper.event.player.PlayerFailMoveEvent.FailReason.CLIPPED_INTO_BLOCK,
                                d0, d1, d2, f, f1, false).isAllowed()) {
                                movementRejected = false;
                            }
                            if (movementRejected) {
                                this.bridge$pushNoTeleportEvent();
                                this.teleport(new PositionMoveRotation(new Vec3(d3, d4, d5), Vec3.ZERO, f, f1), Collections.emptySet()); // CraftBukkit - SPIGOT-1807: Don't call teleport event, when the client thinks the player is falling, because the chunks are not loaded on the client yet.
                                this.player.updateFallDistanceAndCheckFallDamageForClientControlledEntity(
                                    this.player.position().subtract(d3, d4, d5), packetplayinflying.isOnGround());
                                this.player.removeLatestMovementRecording();
                            } else {
                                // Reset to old location first
                                this.player.snapTo(prevX, prevY, prevZ, prevYaw, prevPitch);
                                CraftPlayer player = this.getCraftPlayer();
                                if (!this.hasMoved) {
                                    this.lastPosX = prevX;
                                    this.lastPosY = prevY;
                                    this.lastPosZ = prevZ;
                                    this.lastYaw = prevYaw;
                                    this.lastPitch = prevPitch;
                                    this.hasMoved = true;
                                }
                                Location from = new Location(player.getWorld(), this.lastPosX, this.lastPosY, this.lastPosZ, this.lastYaw, this.lastPitch);
                                Location to = player.getLocation().clone();
                                if (packetplayinflying.hasPos) {
                                    to.setX(packetplayinflying.x);
                                    to.setY(packetplayinflying.y);
                                    to.setZ(packetplayinflying.z);
                                }
                                if (packetplayinflying.hasRot) {
                                    to.setYaw(packetplayinflying.yRot);
                                    to.setPitch(packetplayinflying.xRot);
                                }
                                double delta = Math.pow(this.lastPosX - to.getX(), 2.0) + Math.pow(this.lastPosY - to.getY(), 2.0) + Math.pow(this.lastPosZ - to.getZ(), 2.0);
                                float deltaAngle = Math.abs(this.lastYaw - to.getYaw()) + Math.abs(this.lastPitch - to.getPitch());
                                if ((delta > 1f / 256 || deltaAngle > 10f) && !((ServerPlayerBridge) this.player).bridge$isMovementBlocked()) {
                                    this.lastPosX = to.getX();
                                    this.lastPosY = to.getY();
                                    this.lastPosZ = to.getZ();
                                    this.lastYaw = to.getYaw();
                                    this.lastPitch = to.getPitch();
                                    Location oldTo = to.clone();
                                    PlayerMoveEvent event = new PlayerMoveEvent(player, from, to);
                                    this.cserver.getPluginManager().callEvent(event);
                                    if (event.isCancelled()) {
                                        this.teleport(from);
                                        return;
                                    }
                                    if (!oldTo.equals(event.getTo()) && !event.isCancelled()) {
                                        getCraftPlayer().teleport(event.getTo(), PlayerTeleportEvent.TeleportCause.PLUGIN);
                                        return;
                                    }
                                    if (!from.equals(this.getCraftPlayer().getLocation()) && this.justTeleported) {
                                        this.justTeleported = false;
                                        return;
                                    }
                                }

                                this.player.snapTo(d0, d1, d2, f, f1); // Copied from above
                                boolean autoSpinAttack = this.player.isAutoSpinAttack();
                                this.clientIsFloating = d12 >= -0.03125D
                                    && this.player.gameMode.getGameModeForPlayer() != GameType.SPECTATOR
                                    && !this.server.allowFlight()
                                    && !(this.player.getAbilities().mayfly || ((ServerPlayerBridge) this.player).bridge$platform$mayfly())
                                    && !this.player.hasEffect(MobEffects.LEVITATION)
                                    && !fallFlying
                                    && !autoSpinAttack
                                    && this.noBlocksAround(this.player);
                                // CraftBukkit end
                                this.player.level().getChunkSource().move(this.player);
                                var vec3 = this.player.position().subtract(d3, d4, d5);
                                this.player.setOnGroundWithMovement(packetplayinflying.isOnGround(), packetplayinflying.horizontalCollision(), vec3);
                                this.player.updateFallDistanceAndCheckFallDamageForClientControlledEntity(vec3, packetplayinflying.isOnGround());
                                this.handlePlayerKnownMovement(vec3);
                                if (flag) {
                                    this.player.resetFallDistance();
                                }

                                if (packetplayinflying.isOnGround() || this.player.hasLandedInLiquid() || this.player.onClimbable() || this.player.isSpectator() || fallFlying || autoSpinAttack) {
                                    this.player.tryResetCurrentImpulseContext();
                                }

                                this.player.checkMovementStatistics(this.player.getX() - d3, this.player.getY() - d4, this.player.getZ() - d5);
                                this.lastGoodX = this.player.getX();
                                this.lastGoodY = this.player.getY();
                                this.lastGoodZ = this.player.getZ();
                            }
                        }
                    }
                }
            }
        }
    }

    @Inject(method = "updateAwaitingTeleport", at = @At("RETURN"))
    private void arclight$setAllowedTicks(CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue()) {
            this.allowedPlayerTicks = 20;
        }
    }

    /**
     * @author IzzelAliz
     * @reason
     */
    @Overwrite
    public void handlePlayerAction(ServerboundPlayerActionPacket packetplayinblockdig) {
        PacketUtils.ensureRunningOnSameThread(packetplayinblockdig, (ServerGamePacketListenerImpl) (Object) this, this.player.level());
        if (((ServerPlayerBridge) this.player).bridge$isMovementBlocked()) {
            return;
        }
        BlockPos blockposition = packetplayinblockdig.getPos();
        this.player.resetLastActionTime();
        ServerboundPlayerActionPacket.Action packetplayinblockdig_enumplayerdigtype = packetplayinblockdig.getAction();
        switch (packetplayinblockdig_enumplayerdigtype) {
            case STAB: {
                if (this.player.isSpectator()) {
                    return;
                }
                ItemStack itemInHand = this.player.getItemInHand(InteractionHand.MAIN_HAND);
                if (this.player.cannotAttackWithItem(itemInHand, ATTACK_INDICATOR_TOLERANCE_TICKS)) {
                    return;
                }
                PiercingWeapon piercingWeapon = itemInHand.get(DataComponents.PIERCING_WEAPON);
                if (piercingWeapon != null) {
                    piercingWeapon.attack(this.player, EquipmentSlot.MAINHAND);
                }
                return;
            }
            case SWAP_ITEM_WITH_OFFHAND: {
                if (!this.player.isSpectator()) {
                    // BetterCombat mixin compatibility
                    // https://github.com/ZsoltMolnarrr/BetterCombat/blob/9090f08faf4a3e51256c8a7a13af94a80b6128c0/common/src/main/java/net/bettercombat/mixin/ServerPlayNetworkHandlerMixin.java
                    ItemStack offhandStack = this.player.getItemInHand(InteractionHand.OFF_HAND);
                    var result = bridge$platform$canSwapHandItems(this.player);
                    if (result._1) {
                        return;
                    }
                    ItemStack itemstack = result._2;
                    ItemStack originMainHand = result._3;
                    CraftItemStack mainHand = CraftItemStack.asCraftMirror(itemstack);
                    CraftItemStack offHand = CraftItemStack.asCraftMirror(originMainHand);
                    PlayerSwapHandItemsEvent swapItemsEvent = new PlayerSwapHandItemsEvent(this.getCraftPlayer(), mainHand.clone(), offHand.clone());
                    this.cserver.getPluginManager().callEvent(swapItemsEvent);
                    if (swapItemsEvent.isCancelled()) {
                        return;
                    }
                    if (swapItemsEvent.getOffHandItem().equals(offHand)) {
                        this.player.setItemInHand(InteractionHand.OFF_HAND, originMainHand);
                    } else {
                        this.player.setItemInHand(InteractionHand.OFF_HAND, CraftItemStack.asNMSCopy(swapItemsEvent.getOffHandItem()));
                    }
                    if (swapItemsEvent.getMainHandItem().equals(mainHand)) {
                        this.player.setItemInHand(InteractionHand.MAIN_HAND, itemstack);
                    } else {
                        this.player.setItemInHand(InteractionHand.MAIN_HAND, CraftItemStack.asNMSCopy(swapItemsEvent.getMainHandItem()));
                    }
                    this.player.stopUsingItem();
                }
                return;
            }
            case DROP_ITEM: {
                if (!this.player.isSpectator()) {
                    if (this.lastDropTick != ArclightConstants.currentTick) {
                        this.dropCount = 0;
                        this.lastDropTick = ArclightConstants.currentTick;
                    } else {
                        ++this.dropCount;
                        if (this.dropCount >= 20) {
                            LOGGER.warn(this.player.getScoreboardName() + " dropped their items too quickly!");
                            this.bridge$disconnect("You dropped your items too quickly (Hacking?)");
                            return;
                        }
                    }
                    this.player.drop(false);
                }
                return;
            }
            case DROP_ALL_ITEMS: {
                if (!this.player.isSpectator()) {
                    this.player.drop(true);
                }
                return;
            }
            case RELEASE_USE_ITEM: {
                this.player.releaseUsingItem();
                return;
            }
            case CANCEL_USE_ITEM: {
                this.player.cancelUsingItem();
                if (GlobalConfiguration.get().unsupportedSettings.updateEquipmentOnPlayerActions) {
                    this.player.detectEquipmentUpdates();
                }
                return;
            }
            case START_DESTROY_BLOCK:
            case CHANGE_DESTROY_DIRECTION:
            case ABORT_DESTROY_BLOCK:
            case STOP_DESTROY_BLOCK: {
                this.player.gameMode.handleBlockBreakAction(blockposition, packetplayinblockdig_enumplayerdigtype, packetplayinblockdig.getDirection(), this.player.level().getMaxY(), packetplayinblockdig.getSequence());
                this.player.connection.ackBlockChangesUpTo(packetplayinblockdig.getSequence());
                return;
            }
            default: {
                throw new IllegalArgumentException("Invalid player action");
            }
        }
    }

    @Inject(method = "handleUseItemOn", cancellable = true, at = @At(value = "INVOKE", shift = At.Shift.AFTER, target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/server/level/ServerLevel;)V"))
    private void arclight$frozenUseItem(ServerboundUseItemOnPacket packetIn, CallbackInfo ci) {
        if (((ServerPlayerBridge) this.player).bridge$isMovementBlocked()) {
            ci.cancel();
        }
        if (!this.checkLimit(((TimestampedPacket) (Object) packetIn).bridge$timestamp())) {
            ci.cancel();
        }
    }

    // So, what is SPIGOT-4706 exactly?
    // @Inject(method = "handleUseItemOn", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayerGameMode;useItemOn(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;"))
    // private void arclight$checkDistance(ServerboundUseItemOnPacket packetIn, CallbackInfo ci) {
    //     this.player.stopUsingItem();
    // }

    private int limitedPackets;
    private long lastLimitedPacket = -1;

    private boolean checkLimit(long timestamp) {
        if (lastLimitedPacket != -1 && timestamp - lastLimitedPacket < 30 && limitedPackets++ >= 4) {
            return false;
        }

        if (lastLimitedPacket == -1 || timestamp - lastLimitedPacket >= 30) {
            lastLimitedPacket = timestamp;
            limitedPackets = 0;
            return true;
        }

        return true;
    }

    @Inject(method = "handleUseItem", cancellable = true, at = @At(value = "INVOKE", shift = At.Shift.AFTER, target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/server/level/ServerLevel;)V"))
    private void arclight$spamCheck(ServerboundUseItemPacket packet, CallbackInfo ci) {
        if (((ServerPlayerBridge) this.player).bridge$isMovementBlocked()) {
            ci.cancel();
            return;
        }
        if (!this.checkLimit(((TimestampedPacket) (Object) packet).bridge$timestamp())) {
            ci.cancel();
            return;
        }
    }

    @Decorate(method = "handleUseItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayerGameMode;useItem(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;"))
    private InteractionResult arclight$playerInteractEvent(ServerPlayerGameMode instance, ServerPlayer serverPlayer, net.minecraft.world.level.Level level, ItemStack itemStack, InteractionHand interactionHand, ServerboundUseItemPacket packet) throws Throwable {
        float f2 = Mth.wrapDegrees(packet.yRot());
        float f1 = Mth.wrapDegrees(packet.xRot());
        double d0 = this.player.getX();
        double d2 = this.player.getY() + this.player.getEyeHeight();
        double d3 = this.player.getZ();
        Vec3 vec3d = new Vec3(d0, d2, d3);
        float f3 = Mth.cos(-f2 * 0.017453292f - 3.1415927f);
        float f4 = Mth.sin(-f2 * 0.017453292f - 3.1415927f);
        float f5 = -Mth.cos(-f1 * 0.017453292f);
        float f6 = Mth.sin(-f1 * 0.017453292f);
        float f7 = f4 * f5;
        float f8 = f3 * f5;
        double d4 = this.player.blockInteractionRange();
        Vec3 vec3d2 = vec3d.add(f7 * d4, f6 * d4, f8 * d4);
        HitResult movingobjectposition = this.player.level().clip(new ClipContext(vec3d, vec3d2, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, this.player));
        boolean cancelled;
        if (movingobjectposition == null || movingobjectposition.getType() != HitResult.Type.BLOCK) {
            org.bukkit.event.player.PlayerInteractEvent event = CraftEventFactory.callPlayerInteractEvent(this.player, Action.RIGHT_CLICK_AIR, itemStack, interactionHand);
            cancelled = event.useItemInHand() == Event.Result.DENY;
        } else {
            BlockHitResult movingobjectpositionblock = (BlockHitResult) movingobjectposition;
            if (((ServerPlayerGameModeBridge) player.gameMode).bridge$isFiredInteract() && ((ServerPlayerGameModeBridge) player.gameMode).bridge$getInteractPosition().equals(movingobjectpositionblock.getBlockPos()) && ((ServerPlayerGameModeBridge) player.gameMode).bridge$getInteractHand() == interactionHand && ItemStack.isSameItemSameComponents(((ServerPlayerGameModeBridge) player.gameMode).bridge$getInteractItemStack(), itemStack)) {
                cancelled = ((ServerPlayerGameModeBridge) player.gameMode).bridge$getInteractResult();
            } else {
                org.bukkit.event.player.PlayerInteractEvent event = CraftEventFactory.callPlayerInteractEvent(player, Action.RIGHT_CLICK_BLOCK, movingobjectpositionblock.getBlockPos(), movingobjectpositionblock.getDirection(), itemStack, true, interactionHand, movingobjectpositionblock.getLocation());
                cancelled = event.useItemInHand() == Event.Result.DENY;
            }
            ((ServerPlayerGameModeBridge) player.gameMode).bridge$setFiredInteract(false);
        }
        if (cancelled) {
            ((ServerPlayerBridge) this.player).bridge$getBukkitEntity().updateInventory();
            return (InteractionResult) DecorationOps.cancel().invoke();
        }
        itemStack = this.player.getItemInHand(interactionHand); // Update in case it was changed in the event
        if (itemStack.isEmpty()) {
            return (InteractionResult) DecorationOps.cancel().invoke();
        }
        return (InteractionResult) DecorationOps.callsite().invoke(instance, serverPlayer, level, itemStack, interactionHand);
    }

    @Inject(method = "handleTeleportToEntityPacket", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;teleportTo(Lnet/minecraft/server/level/ServerLevel;DDDLjava/util/Set;FFZ)Z"))
    private void arclight$spectateTeleport(ServerboundTeleportToEntityPacket packetIn, CallbackInfo ci) {
        ((ServerPlayerBridge) this.player).bridge$pushChangeDimensionCause(PlayerTeleportEvent.TeleportCause.SPECTATE);
    }

    @Inject(method = "handleSetCarriedItem", cancellable = true, at = @At(value = "INVOKE", shift = At.Shift.AFTER, target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/server/level/ServerLevel;)V"))
    private void arclight$carriedItemBlocked(ServerboundSetCarriedItemPacket packet, CallbackInfo ci) {
        if (((ServerPlayerBridge) this.player).bridge$isMovementBlocked()) {
            ci.cancel();
        }
    }

    @Inject(method = "handleSetCarriedItem", cancellable = true, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Inventory;setSelectedSlot(I)V"))
    private void arclight$itemHeldEvent(ServerboundSetCarriedItemPacket packet, CallbackInfo ci) {
        PlayerItemHeldEvent event = new PlayerItemHeldEvent(this.getCraftPlayer(), this.player.getInventory().getSelectedSlot(), packet.getSlot());
        this.cserver.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            this.send(new ClientboundSetHeldSlotPacket(this.player.getInventory().getSelectedSlot()));
            this.player.resetLastActionTime();
            ci.cancel();
        }
    }

    @Inject(method = "handleSetCarriedItem", at = @At(value = "INVOKE", shift = At.Shift.AFTER, remap = false, target = "Lorg/slf4j/Logger;warn(Ljava/lang/String;Ljava/lang/Object;)V"))
    private void arclight$kickOutOfBoundClick(ServerboundSetCarriedItemPacket serverboundSetCarriedItemPacket, CallbackInfo ci) {
        this.bridge$disconnect("Invalid hotbar selection (Hacking?)");
    }

    // InitAuther97: use more compatible injections
    @Inject(method = "handleChat", cancellable = true, at = @At("HEAD"))
    private void arclight$skipChatOnShutdown(ServerboundChatPacket serverboundChatPacket, CallbackInfo ci) {
        if (server.isStopped()) {
            ci.cancel();
        }
    }

    @Decorate(method = "handleChat", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;tryHandleChat(Ljava/lang/String;ZLjava/lang/Runnable;)V"))
    private void arclight$wrapChatInPlace(ServerGamePacketListenerImpl instance, String string, boolean bypassHiddenChat, Runnable runnable) throws Throwable {
        DecorationOps.callsite().invoke(instance, string, bypassHiddenChat, (Runnable) RunnableInPlace.wrap(runnable));
    }

    // InitAuther97: don't want to pollute BlockableEventLoop with instanceof check for very rare usages.
    @Decorate(method = "tryHandleChat", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/MinecraftServer;execute(Ljava/lang/Runnable;)V"))
    private void arclight$runInPlaceIfPossible(MinecraftServer instance, Runnable runnable) throws Throwable {
        if (runnable instanceof RunnableInPlace) {
            runnable.run();
        } else {
            DecorationOps.callsite().invoke(instance, runnable);
        }
    }

    @Inject(method = "performSignedChatCommand", cancellable = true, at = @At("HEAD"))
    private void arclight$rejectIfDisconnectSigned(CallbackInfo ci) {
        if (this.player.hasDisconnected()) {
            ci.cancel();
        }
    }

    @Shadow
    private void performUnsignedChatCommand(String command) {
        throw new AssertionError();
    }

    @Override
    public void bridge$handleUnsignedCommand(String command) {
        this.performUnsignedChatCommand(command.startsWith("/") ? command.substring(1) : command);
    }

    @Decorate(method = "performUnsignedChatCommand", inject = true, at = @At("HEAD"))
    private void arclight$commandPreprocessEvent(String s) throws Throwable {
        if (this.player.hasDisconnected()) {
            DecorationOps.cancel().invoke();
            return;
        }
        String command = "/" + s;
        if (GlobalConfiguration.get().logging.commandExecution) {
            LOGGER.info("{} issued server command: {}", this.player.getScoreboardName(), command);
        }

        PlayerCommandPreprocessEvent event = new PlayerCommandPreprocessEvent(getCraftPlayer(), command, new LazyPlayerSet(server));
        this.cserver.getPluginManager().callEvent(event);

        if (event.isCancelled()) {
            DecorationOps.cancel().invoke();
            return;
        }
        s = event.getMessage().substring(1);
        DecorationOps.blackhole().invoke(s);
    }

    /**
     * @author IzzelAliz
     * @reason Process the original signature chain even when a plugin cancels or edits the command.
     */
    @Overwrite
    private void performSignedChatCommand(ServerboundChatCommandSignedPacket packet, LastSeenMessages lastSeenMessages) {
        String command = "/" + packet.command();
        if (GlobalConfiguration.get().logging.commandExecution) {
            LOGGER.info("{} issued server command: {}", this.player.getScoreboardName(), command);
        }
        PlayerCommandPreprocessEvent event = new PlayerCommandPreprocessEvent(getCraftPlayer(), command, new LazyPlayerSet(server));
        this.cserver.getPluginManager().callEvent(event);

        ParseBox.Result parsed = this.parseCommand(packet.command());
        Map<String, PlayerChatMessage> signedArguments;
        try {
            signedArguments = this.collectSignedArguments(packet, parsed.signables(), lastSeenMessages);
        } catch (SignedMessageChain.DecodeException e) {
            this.handleMessageDecodeFailure(e);
            return;
        }
        if (event.isCancelled()) {
            return;
        }
        command = event.getMessage().substring(1);
        if (!command.equals(packet.command())) {
            parsed = this.parseCommand(command);
            signedArguments = Collections.emptyMap();
        }
        CommandSigningContext signingContext = new CommandSigningContext.SignedArguments(signedArguments);
        CommandSourceStack source = this.player.createCommandSourceStack().withSigningContext(signingContext, this.chatMessageChain);
        Commands.performCommand(source, parsed, command);
    }

    @Inject(method = "tryHandleChat", cancellable = true, at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;getChatVisibility()Lnet/minecraft/world/entity/player/ChatVisiblity;"))
    private void arclight$deadMenTellNoTales(String string, boolean bypassHiddenChat, Runnable runnable, CallbackInfo ci) {
        if (this.player.isRemoved()) {
            this.send(new ClientboundSystemChatPacket(Component.translatable("chat.disabled.options").withStyle(ChatFormatting.RED), false));
            ci.cancel();
        }
    }

    public void chat(String s, PlayerChatMessage original, boolean async) {
        if (s.isEmpty() || this.player.getChatVisibility() == ChatVisiblity.HIDDEN) {
            return;
        }
        if (!async && s.startsWith("/")) {
            this.handleCommand(s);
        } else if (this.player.getChatVisibility() != ChatVisiblity.SYSTEM) {
            new ChatProcessor(this.server, this.player, original, async).process();
        }
    }

    private void handleCommand(String s) {
        if (GlobalConfiguration.get().logging.commandExecution) {
            LOGGER.info(this.player.getScoreboardName() + " issued server command: " + s);
        }
        CraftPlayer player = this.getCraftPlayer();
        PlayerCommandPreprocessEvent event = new PlayerCommandPreprocessEvent(player, s, new LazyPlayerSet(this.server));
        this.cserver.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            return;
        }
        try {
            this.cserver.dispatchCommand(event.getPlayer(), event.getMessage().substring(1));
        } catch (CommandException ex) {
            player.sendMessage(ChatColor.RED + "An internal error occurred while attempting to perform this command");
            java.util.logging.Logger.getLogger(ServerGamePacketListenerImpl.class.getName()).log(Level.SEVERE, null, ex);
        }
    }

    /**
     * @author IzzelAliz
     * @reason
     */
    @Overwrite
    private void broadcastChatMessage(PlayerChatMessage playerchatmessage) {
        String s = playerchatmessage.signedContent();
        if (s.isEmpty()) {
            LOGGER.warn(this.player.getScoreboardName() + " tried to send an empty message");
        } else if (getCraftPlayer().isConversing()) {
            final String conversationInput = s;
            ((MinecraftServerBridge) this.server).bridge$queuedProcess(() -> getCraftPlayer().acceptConversationInput(conversationInput));
        } else if (this.player.getChatVisibility() == ChatVisiblity.SYSTEM) { // Re-add "Command Only" flag check
            this.send(new ClientboundSystemChatPacket(Component.translatable("chat.cannotSend").withStyle(ChatFormatting.RED), false));
        } else {
            this.chat(s, playerchatmessage, true);
        }
        // this.server.getPlayerList().broadcastChatMessage(playerchatmessage, this.player, ChatMessageType.bind(ChatMessageType.CHAT, (Entity) this.player));
        this.detectChatRateSpam();
    }

    @Inject(method = "sendPlayerChatMessage", cancellable = true, at = @At("HEAD"))
    private void arclight$cantSee(PlayerChatMessage playerChatMessage, ChatType.Bound bound, CallbackInfo ci) {
        if (!getCraftPlayer().canSeePlayer(playerChatMessage.link().sender())) {
            var filterMask = playerChatMessage.filterMask();
            Component content = filterMask.isEmpty() ? playerChatMessage.decoratedContent()
                : filterMask.applyWithFormatting(playerChatMessage.signedContent());
            if (content != null) {
                sendDisguisedChatMessage(content, bound);
            }
            ci.cancel();
        }
    }

    @Inject(method = "handlePunch(Lnet/minecraft/network/protocol/game/ServerboundPunchPacket;)V", cancellable = true, at = @At(value = "INVOKE", shift = At.Shift.AFTER, target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/server/level/ServerLevel;)V"))
    private void arclight$interactCheck(ServerboundPunchPacket packet, CallbackInfo ci) {
        if (((ServerPlayerBridge) this.player).bridge$isMovementBlocked()) {
            ci.cancel();
        }
    }

    @Inject(method = "handlePunch(Lnet/minecraft/network/protocol/game/ServerboundPunchPacket;)V", cancellable = true, at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;swing(Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/item/component/SwingAnimation;Z)Z"))
    private void arclight$animateEvents(ServerboundPunchPacket packet, CallbackInfo ci) {
        float f1 = this.player.getXRot();
        float f2 = this.player.getYRot();
        double d0 = this.player.getX();
        double d2 = this.player.getY() + this.player.getEyeHeight();
        double d3 = this.player.getZ();
        double d4 = ((PlayerBridge) this.player).bridge$platform$getBlockReach();
        var origin = new Location(this.player.level().bridge$getWorld(), d0, d2, d3, f1, f2);
        var result = this.player.level().bridge$getWorld().rayTrace(origin, origin.getDirection(), d4, org.bukkit.FluidCollisionMode.NEVER, false, 0.1, entity -> {
            Entity handle = ((CraftEntity) entity).getHandle();
            return handle != this.player && ((ServerPlayerBridge) this.player).bridge$getBukkitEntity().canSee(entity) && !handle.isSpectator() && handle.isPickable() && !handle.isPassengerOfSameVehicle(player);
        });
        if (result == null) {
            CraftEventFactory.callPlayerInteractEvent(this.player, Action.LEFT_CLICK_AIR, this.player.getInventory().getSelectedItem(), InteractionHand.MAIN_HAND);
        }
    }

    @Inject(method = "handlePlayerCommand", cancellable = true, at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;resetLastActionTime()V"))
    private void arclight$toggleAction(ServerboundPlayerCommandPacket packetIn, CallbackInfo ci) {
        if (this.player.isRemoved()) {
            ci.cancel();
            return;
        }
        if (false) {
            PlayerToggleSneakEvent event = new PlayerToggleSneakEvent(this.getCraftPlayer(), false);
            this.cserver.getPluginManager().callEvent(event);
            if (event.isCancelled()) {
                ci.cancel();
            }
        } else if (packetIn.getAction() == ServerboundPlayerCommandPacket.Action.START_SPRINTING || packetIn.getAction() == ServerboundPlayerCommandPacket.Action.STOP_SPRINTING) {
            PlayerToggleSprintEvent e2 = new PlayerToggleSprintEvent(this.getCraftPlayer(), packetIn.getAction() == ServerboundPlayerCommandPacket.Action.START_SPRINTING);
            this.cserver.getPluginManager().callEvent(e2);
            if (e2.isCancelled()) {
                ci.cancel();
            }
        }
    }

    @Inject(method = "handleInteract", cancellable = true, at = @At(value = "INVOKE", shift = At.Shift.AFTER, target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/server/level/ServerLevel;)V"))
    private void arclight$interactCheck(ServerboundInteractPacket packet, CallbackInfo ci) {
        if (((ServerPlayerBridge) this.player).bridge$isMovementBlocked()) {
            ci.cancel();
            return;
        }
        final ServerLevel world = this.player.level();
        final Entity entity = world.getEntityOrPart(packet.entityId());
        if (entity == player && !player.isSpectator()) {
            bridge$disconnect("Cannot interact with self!");
            ci.cancel();
        }
    }

    @Inject(method = "handleClientCommand", at = @At(value = "INVOKE", ordinal = 0, target = "Lnet/minecraft/server/players/PlayerList;respawn(Lnet/minecraft/server/level/ServerPlayer;ZLnet/minecraft/world/entity/Entity$RemovalReason;)Lnet/minecraft/server/level/ServerPlayer;"))
    private void arclight$respawnChangeDim(ServerboundClientCommandPacket packet, CallbackInfo ci) {
        ((PlayerListBridge) this.server.getPlayerList()).bridge$pushRespawnCause(PlayerRespawnEvent.RespawnReason.END_PORTAL);
    }

    @Inject(method = "handleClientCommand", at = @At(value = "INVOKE", ordinal = 1, target = "Lnet/minecraft/server/players/PlayerList;respawn(Lnet/minecraft/server/level/ServerPlayer;ZLnet/minecraft/world/entity/Entity$RemovalReason;)Lnet/minecraft/server/level/ServerPlayer;"))
    private void arclight$respawnKilled(ServerboundClientCommandPacket packet, CallbackInfo ci) {
        ((PlayerListBridge) this.server.getPlayerList()).bridge$pushRespawnCause(PlayerRespawnEvent.RespawnReason.DEATH);
    }

    private transient InventoryCloseEvent.Reason arclight$inventoryCloseReason;

    @Override
    public void bridge$handleContainerClose(ServerboundContainerClosePacket packet, InventoryCloseEvent.Reason reason) {
        InventoryCloseEvent.Reason previous = this.arclight$inventoryCloseReason;
        this.arclight$inventoryCloseReason = reason;
        try {
            this.handleContainerClose(packet);
        } finally {
            this.arclight$inventoryCloseReason = previous;
        }
    }

    @WrapOperation(method = "handleContainerClose(Lnet/minecraft/network/protocol/game/ServerboundContainerClosePacket;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;doCloseContainer()V"), require = 1, expect = 1, allow = 1)
    private void arclight$withInventoryCloseReason(ServerPlayer player, Operation<Void> original) {
        InventoryCloseEvent.Reason reason = this.arclight$inventoryCloseReason;
        ((ServerPlayerBridge) player).bridge$withContainerCloseReason(
            reason == null ? InventoryCloseEvent.Reason.PLAYER : reason, () -> original.call(player));
    }

    @Inject(method = "handleContainerClose", cancellable = true, at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;doCloseContainer()V"))
    private void arclight$invClose(ServerboundContainerClosePacket packetIn, CallbackInfo ci) {
        if (((ServerPlayerBridge) this.player).bridge$isMovementBlocked()) {
            ci.cancel();
        }
        // The close event is handled once by ServerPlayer#doCloseContainer.
    }

    @WrapOperation(method = {"handleSetBeaconPacket", "handlePlaceRecipe", "handleContainerButtonClick"}, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/inventory/AbstractContainerMenu;stillValid(Lnet/minecraft/world/entity/player/Player;)Z"), require = 3, allow = 3)
    private boolean arclight$validateAbstractContainerMenu(AbstractContainerMenu menu, net.minecraft.world.entity.player.Player player, Operation<Boolean> original) {
        return original.call(menu, player) && menu.bridge$validateMenu(player);
    }

    @WrapOperation(method = "handleRenameItem", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/inventory/AnvilMenu;stillValid(Lnet/minecraft/world/entity/player/Player;)Z"), require = 1, allow = 1)
    private boolean arclight$validateAnvilMenu(AnvilMenu menu, net.minecraft.world.entity.player.Player player, Operation<Boolean> original) {
        return original.call(menu, player) && menu.bridge$validateMenu(player);
    }

    @WrapOperation(method = "handleSelectTrade", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/inventory/MerchantMenu;stillValid(Lnet/minecraft/world/entity/player/Player;)Z"), require = 1, allow = 1)
    private boolean arclight$validateMerchantMenu(MerchantMenu menu, net.minecraft.world.entity.player.Player player, Operation<Boolean> original) {
        return original.call(menu, player) && menu.bridge$validateMenu(player);
    }

    /**
     * @author IzzelAliz
     * @reason
     */
    @Overwrite
    public void handleContainerClick(ServerboundContainerClickPacket packet) {
        PacketUtils.ensureRunningOnSameThread(packet, (ServerGamePacketListenerImpl) (Object) this, this.player.level());
        if (((ServerPlayerBridge) this.player).bridge$isMovementBlocked()) {
            return;
        }
        this.player.resetLastActionTime();
        if (this.player.containerMenu.containerId == packet.containerId() && this.player.containerMenu.bridge$stillValidWithApi(this.player)) { // CraftBukkit
            boolean cancelled = this.player.isSpectator(); // CraftBukkit - see below if
            if (false/*this.player.isSpectator()*/) { // CraftBukkit
                this.player.containerMenu.sendAllDataToRemote();
            } else if (!this.player.containerMenu.bridge$stillValidWithApi(this.player)) {
                LOGGER.debug("Player {} interacted with invalid menu {}", this.player, this.player.containerMenu);
            } else {
                if (!this.player.containerMenu.isValidSlotIndex(packet.slotNum())) {
                    LOGGER.debug("Player {} clicked invalid slot index {}, available slots: {}", this.player.getName(), packet.slotNum(), this.player.containerMenu.slots.size());
                    return;
                }
                boolean flag = packet.stateId() != this.player.containerMenu.getStateId();

                if (packet.slotNum() < -1 && packet.slotNum() != -999) {
                    return;
                }
                this.player.containerMenu.suppressRemoteUpdates();
                // CraftBukkit start - Call InventoryClickEvent

                ServerPlayer owner = this.player;
                InventoryView inventory;
                try {
                    ArclightCaptures.captureContainerOwner(owner);
                    inventory = ((AbstractContainerMenuBridge) this.player.containerMenu).bridge$getBukkitView();
                } finally {
                    ArclightCaptures.popContainerOwner(owner);
                }
                InventoryType.SlotType type = inventory.getSlotType(packet.slotNum());

                InventoryClickEvent event;
                ClickType click = ClickType.UNKNOWN;
                InventoryAction action = InventoryAction.UNKNOWN;

                switch (packet.containerInput()) {
                    case PICKUP:
                        if (packet.buttonNum() == 0) {
                            click = ClickType.LEFT;
                        } else if (packet.buttonNum() == 1) {
                            click = ClickType.RIGHT;
                        }
                        if (packet.buttonNum() == 0 || packet.buttonNum() == 1) {
                            action = InventoryAction.NOTHING; // Don't want to repeat ourselves
                            if (packet.slotNum() == -999) {
                                if (!player.containerMenu.getCarried().isEmpty()) {
                                    action = packet.buttonNum() == 0 ? InventoryAction.DROP_ALL_CURSOR : InventoryAction.DROP_ONE_CURSOR;
                                }
                            } else if (packet.slotNum() < 0) {
                                action = InventoryAction.NOTHING;
                            } else {
                                Slot slot = this.player.containerMenu.getSlot(packet.slotNum());
                                if (slot != null) {
                                    ItemStack clickedItem = slot.getItem();
                                    ItemStack cursor = player.containerMenu.getCarried();
                                    if (clickedItem.isEmpty()) {
                                        if (!cursor.isEmpty()) {
                                            action = packet.buttonNum() == 0 ? InventoryAction.PLACE_ALL : InventoryAction.PLACE_ONE;
                                        }
                                    } else if (slot.mayPickup(player)) {
                                        if (cursor.isEmpty()) {
                                            action = packet.buttonNum() == 0 ? InventoryAction.PICKUP_ALL : InventoryAction.PICKUP_HALF;
                                        } else if (slot.mayPlace(cursor)) {
                                            if (ItemStack.isSameItemSameComponents(clickedItem, cursor)) {
                                                int toPlace = packet.buttonNum() == 0 ? cursor.getCount() : 1;
                                                toPlace = Math.min(toPlace, clickedItem.getMaxStackSize() - clickedItem.getCount());
                                                toPlace = Math.min(toPlace, slot.container.getMaxStackSize() - clickedItem.getCount());
                                                if (toPlace == 1) {
                                                    action = InventoryAction.PLACE_ONE;
                                                } else if (toPlace == cursor.getCount()) {
                                                    action = InventoryAction.PLACE_ALL;
                                                } else if (toPlace < 0) {
                                                    action = toPlace != -1 ? InventoryAction.PICKUP_SOME : InventoryAction.PICKUP_ONE; // this happens with oversized stacks
                                                } else if (toPlace != 0) {
                                                    action = InventoryAction.PLACE_SOME;
                                                }
                                            } else if (cursor.getCount() <= slot.getMaxStackSize()) {
                                                action = InventoryAction.SWAP_WITH_CURSOR;
                                            }
                                        } else if (ItemStack.isSameItemSameComponents(cursor, clickedItem)) {
                                            if (clickedItem.getCount() >= 0) {
                                                if (clickedItem.getCount() + cursor.getCount() <= cursor.getMaxStackSize()) {
                                                    // As of 1.5, this is result slots only
                                                    action = InventoryAction.PICKUP_ALL;
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        break;
                    // TODO check on updates
                    case QUICK_MOVE:
                        if (packet.buttonNum() == 0) {
                            click = ClickType.SHIFT_LEFT;
                        } else if (packet.buttonNum() == 1) {
                            click = ClickType.SHIFT_RIGHT;
                        }
                        if (packet.buttonNum() == 0 || packet.buttonNum() == 1) {
                            if (packet.slotNum() < 0) {
                                action = InventoryAction.NOTHING;
                            } else {
                                Slot slot = this.player.containerMenu.getSlot(packet.slotNum());
                                if (slot != null && slot.mayPickup(this.player) && slot.hasItem()) {
                                    action = InventoryAction.MOVE_TO_OTHER_INVENTORY;
                                } else {
                                    action = InventoryAction.NOTHING;
                                }
                            }
                        }
                        break;
                    case SWAP:
                        if ((packet.buttonNum() >= 0 && packet.buttonNum() < 9) || packet.buttonNum() == 40) {
                            click = (packet.buttonNum() == 40) ? ClickType.SWAP_OFFHAND : ClickType.NUMBER_KEY;
                            Slot clickedSlot = this.player.containerMenu.getSlot(packet.slotNum());
                            if (clickedSlot.mayPickup(player)) {
                                ItemStack hotbar = this.player.getInventory().getItem(packet.buttonNum());
                                boolean canCleanSwap = hotbar.isEmpty() || (clickedSlot.container == player.getInventory() && clickedSlot.mayPlace(hotbar)); // the slot will accept the hotbar item
                                if (clickedSlot.hasItem()) {
                                    if (canCleanSwap) {
                                        action = InventoryAction.HOTBAR_SWAP;
                                    } else {
                                        action = InventoryAction.HOTBAR_MOVE_AND_READD;
                                    }
                                } else if (!clickedSlot.hasItem() && !hotbar.isEmpty() && clickedSlot.mayPlace(hotbar)) {
                                    action = InventoryAction.HOTBAR_SWAP;
                                } else {
                                    action = InventoryAction.NOTHING;
                                }
                            } else {
                                action = InventoryAction.NOTHING;
                            }
                        }
                        break;
                    case CLONE:
                        if (packet.buttonNum() == 2) {
                            click = ClickType.MIDDLE;
                            if (packet.slotNum() < 0) {
                                action = InventoryAction.NOTHING;
                            } else {
                                Slot slot = this.player.containerMenu.getSlot(packet.slotNum());
                                if (slot != null && slot.hasItem() && player.getAbilities().instabuild && player.containerMenu.getCarried().isEmpty()) {
                                    action = InventoryAction.CLONE_STACK;
                                } else {
                                    action = InventoryAction.NOTHING;
                                }
                            }
                        } else {
                            click = ClickType.UNKNOWN;
                            action = InventoryAction.UNKNOWN;
                        }
                        break;
                    case THROW:
                        if (packet.slotNum() >= 0) {
                            if (packet.buttonNum() == 0) {
                                click = ClickType.DROP;
                                Slot slot = this.player.containerMenu.getSlot(packet.slotNum());
                                if (slot != null && slot.hasItem() && slot.mayPickup(player) && !slot.getItem().isEmpty() && slot.getItem().getItem() != Item.byBlock(Blocks.AIR)) {
                                    action = InventoryAction.DROP_ONE_SLOT;
                                } else {
                                    action = InventoryAction.NOTHING;
                                }
                            } else if (packet.buttonNum() == 1) {
                                click = ClickType.CONTROL_DROP;
                                Slot slot = this.player.containerMenu.getSlot(packet.slotNum());
                                if (slot != null && slot.hasItem() && slot.mayPickup(player) && !slot.getItem().isEmpty() && slot.getItem().getItem() != Item.byBlock(Blocks.AIR)) {
                                    action = InventoryAction.DROP_ALL_SLOT;
                                } else {
                                    action = InventoryAction.NOTHING;
                                }
                            }
                        } else {
                            // Sane default (because this happens when they are holding nothing. Don't ask why.)
                            click = ClickType.LEFT;
                            if (packet.buttonNum() == 1) {
                                click = ClickType.RIGHT;
                            }
                            action = InventoryAction.NOTHING;
                        }
                        break;
                    case QUICK_CRAFT:
                        break;
                    case PICKUP_ALL:
                        click = ClickType.DOUBLE_CLICK;
                        action = InventoryAction.NOTHING;
                        if (packet.slotNum() >= 0 && !this.player.containerMenu.getCarried().isEmpty()) {
                            ItemStack cursor = this.player.containerMenu.getCarried();
                            action = InventoryAction.NOTHING;
                            // Quick check for if we have any of the item
                            if (inventory.getTopInventory().contains(CraftItemType.minecraftToBukkit(cursor.getItem())) || inventory.getBottomInventory().contains(CraftItemType.minecraftToBukkit(cursor.getItem()))) {
                                action = InventoryAction.COLLECT_TO_CURSOR;
                            }
                        }
                        break;
                    default:
                        break;
                }

                if (packet.containerInput() == net.minecraft.world.inventory.ContainerInput.QUICK_CRAFT || this.player.containerMenu.quickcraftStatus != 0) {
                    this.player.containerMenu.clicked(packet.slotNum(), packet.buttonNum(), packet.containerInput(), this.player);
                } else {
                    if (click == ClickType.NUMBER_KEY) {
                        event = new InventoryClickEvent(inventory, type, packet.slotNum(), click, action, packet.buttonNum());
                    } else {
                        event = new InventoryClickEvent(inventory, type, packet.slotNum(), click, action);
                    }

                    org.bukkit.inventory.Inventory top = inventory.getTopInventory();
                    if (packet.slotNum() == 0 && top instanceof CraftingInventory) {
                        org.bukkit.inventory.Recipe recipe = ((CraftingInventory) top).getRecipe();
                        if (recipe != null) {
                            if (click == ClickType.NUMBER_KEY) {
                                event = new CraftItemEvent(recipe, inventory, type, packet.slotNum(), click, action, packet.buttonNum());
                            } else {
                                event = new CraftItemEvent(recipe, inventory, type, packet.slotNum(), click, action);
                            }
                        }
                    }

                    if (packet.slotNum() == 3 && top instanceof SmithingInventory) {
                        org.bukkit.inventory.ItemStack result = ((SmithingInventory) top).getResult();
                        if (result != null) {
                            if (click == ClickType.NUMBER_KEY) {
                                event = new SmithItemEvent(inventory, type, packet.slotNum(), click, action, packet.buttonNum());
                            } else {
                                event = new SmithItemEvent(inventory, type, packet.slotNum(), click, action);
                            }
                        }
                    }

                    if (packet.slotNum() == net.minecraft.world.inventory.CartographyTableMenu.RESULT_SLOT
                        && top instanceof org.bukkit.inventory.CartographyInventory cartographyInventory) {
                        org.bukkit.inventory.ItemStack result = cartographyInventory.getResult();
                        if (result != null && !result.isEmpty()) {
                            if (click == ClickType.NUMBER_KEY) {
                                event = new io.papermc.paper.event.player.CartographyItemEvent(inventory, type, packet.slotNum(), click, action, packet.buttonNum());
                            } else {
                                event = new io.papermc.paper.event.player.CartographyItemEvent(inventory, type, packet.slotNum(), click, action);
                            }
                        }
                    }

                    event.setCancelled(cancelled);
                    AbstractContainerMenu oldContainer = this.player.containerMenu; // SPIGOT-1224
                    cserver.getPluginManager().callEvent(event);
                    if (this.player.containerMenu != oldContainer) {
                        oldContainer.resumeRemoteUpdates();
                        return;
                    }

                    switch (event.getResult()) {
                        case ALLOW:
                        case DEFAULT:
                            this.player.containerMenu.clicked(packet.slotNum(), packet.buttonNum(), packet.containerInput(), this.player);
                            break;
                        case DENY:
                            /* Needs enum constructor in InventoryAction
                            if (action.modifiesOtherSlots()) {

                            } else {
                                if (action.modifiesCursor()) {
                                    this.player.playerConnection.sendPacket(new Packet103SetSlot(-1, -1, this.player.inventory.getCarried()));
                                }
                                if (action.modifiesClicked()) {
                                    this.player.playerConnection.sendPacket(new Packet103SetSlot(this.player.activeContainer.windowId, packet102windowclick.slot, this.player.activeContainer.getSlot(packet102windowclick.slot).getItem()));
                                }
                            }*/
                            switch (action) {
                                // Modified other slots
                                case PICKUP_ALL:
                                case MOVE_TO_OTHER_INVENTORY:
                                case HOTBAR_MOVE_AND_READD:
                                case HOTBAR_SWAP:
                                case COLLECT_TO_CURSOR:
                                case UNKNOWN:
                                    this.player.containerMenu.sendAllDataToRemote();
                                    break;
                                // Modified cursor and clicked
                                case PICKUP_SOME:
                                case PICKUP_HALF:
                                case PICKUP_ONE:
                                case PLACE_ALL:
                                case PLACE_SOME:
                                case PLACE_ONE:
                                case SWAP_WITH_CURSOR:
                                    this.player.connection.send(new ClientboundContainerSetSlotPacket(-1, -1, this.player.inventoryMenu.incrementStateId(), this.player.containerMenu.getCarried()));
                                    this.player.connection.send(new ClientboundContainerSetSlotPacket(this.player.containerMenu.containerId, this.player.inventoryMenu.incrementStateId(), packet.slotNum(), this.player.containerMenu.getSlot(packet.slotNum()).getItem()));
                                    break;
                                // Modified clicked only
                                case DROP_ALL_SLOT:
                                case DROP_ONE_SLOT:
                                    this.player.connection.send(new ClientboundContainerSetSlotPacket(this.player.containerMenu.containerId, this.player.inventoryMenu.incrementStateId(), packet.slotNum(), this.player.containerMenu.getSlot(packet.slotNum()).getItem()));
                                    break;
                                // Modified cursor only
                                case DROP_ALL_CURSOR:
                                case DROP_ONE_CURSOR:
                                case CLONE_STACK:
                                    this.player.connection.send(new ClientboundContainerSetSlotPacket(-1, -1, this.player.inventoryMenu.incrementStateId(), this.player.containerMenu.getCarried()));
                                    break;
                                // Nothing
                                case NOTHING:
                                    break;
                            }
                    }

                    if (event instanceof CraftItemEvent || event instanceof SmithItemEvent) {
                        // Need to update the inventory on crafting to
                        // correctly support custom recipes
                        player.containerMenu.sendAllDataToRemote();
                    }
                }
                // CraftBukkit end

                for (var entry : Int2ObjectMaps.fastIterable(packet.changedSlots())) {
                    this.player.containerMenu.setRemoteSlotUnsafe(entry.getIntKey(), entry.getValue());
                }

                this.player.containerMenu.setRemoteCarried(packet.carriedItem());
                this.player.containerMenu.resumeRemoteUpdates();
                if (flag) {
                    this.player.containerMenu.broadcastFullState();
                } else {
                    this.player.containerMenu.broadcastChanges();
                }
            }
        }
    }

    @Inject(method = "handleRecipeBookChangeSettingsPacket", at = @At(value = "INVOKE", target = "Lnet/minecraft/stats/ServerRecipeBook;setBookSetting(Lnet/minecraft/world/inventory/RecipeBookType;ZZ)V"))
    private void arclight$recipeBookSettings(ServerboundRecipeBookChangeSettingsPacket packet, CallbackInfo ci) {
        CraftEventFactory.callRecipeBookSettingsEvent(this.player, packet.getBookType(), packet.isOpen(), packet.isFiltering());
    }

    @Inject(method = "handleContainerButtonClick", cancellable = true, at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;resetLastActionTime()V"))
    private void arclight$noEnchant(ServerboundContainerButtonClickPacket packetIn, CallbackInfo ci) {
        if (((ServerPlayerBridge) player).bridge$isMovementBlocked()) {
            ci.cancel();
        }
    }

    // Spigot gates data export, not the ordinary pick or creative inventory update.
    @Decorate(method = "handlePickItemFromBlock(Lnet/minecraft/network/protocol/game/ServerboundPickItemFromBlockPacket;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;addBlockDataToItem(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/item/ItemStack;)V"))
    private void arclight$nbtCopy(BlockState blockState, ServerLevel level, BlockPos pos, ItemStack itemStack) throws Throwable {
        if (this.player.bridge$getBukkitEntity().hasPermission("minecraft.nbt.copy")) {
            DecorationOps.callsite().invoke(blockState, level, pos, itemStack);
        }
    }

    /**
     * @author IzzelAliz
     * @reason
     */
    @Overwrite
    public void handleSetCreativeModeSlot(final ServerboundSetCreativeModeSlotPacket packetplayinsetcreativeslot) {
        PacketUtils.ensureRunningOnSameThread(packetplayinsetcreativeslot, (ServerGamePacketListenerImpl) (Object) this, this.player.level());
        if (this.player.gameMode.isCreative()) {
            final boolean flag = packetplayinsetcreativeslot.slotNum() < 0;
            ItemStack itemstack = packetplayinsetcreativeslot.itemStack();

            if (!itemstack.isItemEnabled(this.player.level().enabledFeatures())) {
                return;
            }

            final boolean flag2 = packetplayinsetcreativeslot.slotNum() >= 1 && packetplayinsetcreativeslot.slotNum() <= 45;
            boolean flag3 = itemstack.isEmpty() || itemstack.getCount() <= itemstack.getMaxStackSize();
            if (flag || (flag2 && !ItemStack.matches(this.player.inventoryMenu.getSlot(packetplayinsetcreativeslot.slotNum()).getItem(), packetplayinsetcreativeslot.itemStack()))) {
                final InventoryView inventory = ((AbstractContainerMenuBridge) this.player.inventoryMenu).bridge$getBukkitView();
                final org.bukkit.inventory.ItemStack item = CraftItemStack.asBukkitCopy(packetplayinsetcreativeslot.itemStack());
                InventoryType.SlotType type = InventoryType.SlotType.QUICKBAR;
                if (flag) {
                    type = InventoryType.SlotType.OUTSIDE;
                } else if (packetplayinsetcreativeslot.slotNum() < 36) {
                    if (packetplayinsetcreativeslot.slotNum() >= 5 && packetplayinsetcreativeslot.slotNum() < 9) {
                        type = InventoryType.SlotType.ARMOR;
                    } else {
                        type = InventoryType.SlotType.CONTAINER;
                    }
                }
                final InventoryCreativeEvent event = new InventoryCreativeEvent(inventory, type, flag ? -999 : packetplayinsetcreativeslot.slotNum(), item);
                this.cserver.getPluginManager().callEvent(event);
                itemstack = CraftItemStack.asNMSCopy(event.getCursor());
                switch (event.getResult()) {
                    case ALLOW: {
                        flag3 = true;
                        break;
                    }
                    case DEFAULT:
                        break;
                    case DENY: {
                        if (packetplayinsetcreativeslot.slotNum() >= 0) {
                            this.player.inventoryMenu.sendAllDataToRemote();
                        }
                        return;
                    }
                }
            }
            if (flag2 && flag3) {
                this.player.inventoryMenu.getSlot(packetplayinsetcreativeslot.slotNum()).setByPlayer(itemstack);
                this.player.inventoryMenu.broadcastChanges();
            } else if (flag && flag3 && this.dropSpamThrottler.isUnderThreshold()) {
                this.dropSpamThrottler.increment();
                this.player.drop(itemstack, true, net.minecraft.util.Prediction.PREDICTED);
            } else if (flag && flag3) {
                LOGGER.warn("Player {} tried to drop an item too quickly", this.player.getScoreboardName());
            }
        }
    }

    @Inject(method = "updateSignText", cancellable = true, at = @At("HEAD"))
    private void arclight$updateSignText(ServerboundSignUpdatePacket p_9923_, List<FilteredText> p_9924_, CallbackInfo ci) {
        if (((ServerPlayerBridge) player).bridge$isMovementBlocked()) {
            ci.cancel();
        }
    }

    /**
     * @author IzzelAliz
     * @reason
     */
    @Overwrite
    public void handlePlayerAbilities(ServerboundPlayerAbilitiesPacket packet) {
        PacketUtils.ensureRunningOnSameThread(packet, (ServerGamePacketListenerImpl) (Object) this, this.player.level());
        if ((this.player.getAbilities().mayfly || ((ServerPlayerBridge) this.player).bridge$platform$mayfly()) && this.player.getAbilities().flying != packet.isFlying()) {
            PlayerToggleFlightEvent event = new PlayerToggleFlightEvent(getCraftPlayer(), packet.isFlying());
            this.cserver.getPluginManager().callEvent(event);
            if (!event.isCancelled()) {
                this.player.getAbilities().flying = packet.isFlying();
            } else {
                this.player.onUpdateAbilities();
            }
        }
    }

    private transient boolean arclight$noTeleportEvent;
    private transient boolean arclight$teleportCancelled;

    @Decorate(method = "teleport(Lnet/minecraft/world/entity/PositionMoveRotation;Ljava/util/Set;)V", inject = true, at = @At("HEAD"))
    private void arclight$teleportEvent(PositionMoveRotation positionMoveRotation, Set<Relative> relativeSet) throws Throwable {
        PositionMoveRotation absolutePosition = PositionMoveRotation.calculateAbsolute(PositionMoveRotation.of(this.player), positionMoveRotation, relativeSet);
        PlayerTeleportEvent.TeleportCause cause = arclight$cause == null ? PlayerTeleportEvent.TeleportCause.UNKNOWN : arclight$cause;
        arclight$cause = null;
        Player player = this.getCraftPlayer();
        Location from = player.getLocation();
        Location to = new Location(this.getCraftPlayer().getWorld(), absolutePosition.position().x, absolutePosition.position().y, absolutePosition.position().z, absolutePosition.yRot(), absolutePosition.xRot());
        if (!arclight$noTeleportEvent && !from.equals(to)) {
            PlayerTeleportEvent event = new PlayerTeleportEvent(player, from.clone(), to.clone(), cause, CraftEntity.relativesToAPI(relativeSet));
            this.cserver.getPluginManager().callEvent(event);
            if (event.isCancelled() || !to.equals(event.getTo())) {
                relativeSet = Collections.emptySet();
                to = (event.isCancelled() ? event.getFrom() : event.getTo());
                positionMoveRotation = new PositionMoveRotation(CraftLocation.toVec3(to), Vec3.ZERO, to.getYaw(), to.getPitch());
            }
            arclight$teleportCancelled = event.isCancelled();
        } else {
            arclight$teleportCancelled = false;
        }
        arclight$noTeleportEvent = false;

        if (Float.isNaN(positionMoveRotation.yRot())) {
            positionMoveRotation = new PositionMoveRotation(positionMoveRotation.position(), positionMoveRotation.deltaMovement(), 0.0f, positionMoveRotation.xRot());
        }
        if (Float.isNaN(positionMoveRotation.xRot())) {
            positionMoveRotation = new PositionMoveRotation(positionMoveRotation.position(), positionMoveRotation.deltaMovement(), positionMoveRotation.yRot(), 0.0f);
        }
        this.justTeleported = true;
        DecorationOps.blackhole().invoke(positionMoveRotation, relativeSet);
    }

    @Inject(method = "teleport(Lnet/minecraft/world/entity/PositionMoveRotation;Ljava/util/Set;)V", require = 1, allow = 1,
        at = @At(value = "INVOKE", shift = At.Shift.AFTER, target = "Lnet/minecraft/server/level/ServerPlayer;teleportSetPosition(Lnet/minecraft/world/entity/PositionMoveRotation;Ljava/util/Set;)V"))
    private void arclight$positionRidersAfterTeleport(CallbackInfo ci) {
        if (((ServerPlayerBridge) this.player).bridge$isValid()) {
            for (Entity passenger : this.player.getIndirectPassengers()) {
                passenger.getVehicle().positionRider(passenger);
            }
        }
    }

    public void teleport(double d0, double d1, double d2, float f, float f1, PlayerTeleportEvent.TeleportCause cause) {
        this.teleport(d0, d1, d2, f, f1, Collections.emptySet(), cause);
    }

    public void teleport(double d0, double d1, double d2, float f, float f1, Set<Relative> set, PlayerTeleportEvent.TeleportCause cause) {
        bridge$pushTeleportCause(cause);
        this.teleport(new PositionMoveRotation(new Vec3(d0, d1, d2), Vec3.ZERO, f, f1), set);
    }

    public void teleport(Location dest) {
        arclight$noTeleportEvent = true;
        this.teleport(new PositionMoveRotation(new Vec3(dest.getX(), dest.getY(), dest.getZ()), Vec3.ZERO, dest.getYaw(), dest.getPitch()), Collections.emptySet());
        arclight$noTeleportEvent = false;
    }

    @Override
    public void bridge$internalTeleport(PositionMoveRotation position, Set<Relative> relatives) {
        boolean previous = this.arclight$noTeleportEvent;
        this.arclight$noTeleportEvent = true;
        try {
            this.teleport(position, relatives);
        } finally {
            this.arclight$noTeleportEvent = previous;
        }
    }

    @Override
    public void bridge$pushNoTeleportEvent() {
        arclight$noTeleportEvent = true;
    }

    private transient PlayerTeleportEvent.TeleportCause arclight$cause;

    @Override
    public void bridge$pushTeleportCause(PlayerTeleportEvent.TeleportCause cause) {
        arclight$cause = cause;
    }

    @Override
    public void bridge$teleport(Location dest) {
        teleport(dest);
    }

    @Override
    public boolean bridge$teleportCancelled() {
        return arclight$teleportCancelled;
    }

    public SocketAddress getRawAddress() {
        return this.connection.channel.remoteAddress();
    }

    @Override
    public Location bridge$getLastMoveEventLocation() {
        return new Location(this.getCraftPlayer().getWorld(), this.lastPosX, this.lastPosY, this.lastPosZ, this.lastYaw, this.lastPitch);
    }

    @Override
    public void arclight$platform$setLastPosX(double d) {
        lastPosX = d;
    }

    @Override
    public void arclight$platform$setLastPosY(double d) {
        lastPosY = d;
    }

    @Override
    public void arclight$platform$setLastPosZ(double d) {
        lastPosZ = d;
    }

    @Override
    public void arclight$platform$setLastPitch(float f) {
        lastPitch = f;
    }

    @Override
    public void arclight$platform$setLastYaw(float f) {
        lastYaw = f;
    }
    @Decorate(method = "handleMovePlayer(Lnet/minecraft/network/protocol/game/ServerboundMovePlayerPacket;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;jumpFromGround()V"),
        require = 1, allow = 1)
    private void arclight$playerJump(ServerPlayer player, @Local(ordinal = 0) ServerboundMovePlayerPacket packet) throws Throwable {
        Player bukkitPlayer = this.bridge$getCraftPlayer();
        Location from = this.bridge$getLastMoveEventLocation();
        Location to = bukkitPlayer.getLocation().clone();
        // Jump destinations are the raw fields actually present in the packet,
        // unlike the clamped/wrapped destination supplied to fail-move events.
        if (packet.hasPosition()) {
            to.setX(packet.getX(to.getX()));
            to.setY(packet.getY(to.getY()));
            to.setZ(packet.getZ(to.getZ()));
        }
        if (packet.hasRotation()) {
            to.setYaw(packet.getYRot(to.getYaw()));
            to.setPitch(packet.getXRot(to.getPitch()));
        }

        com.destroystokyo.paper.event.player.PlayerJumpEvent event = new com.destroystokyo.paper.event.player.PlayerJumpEvent(bukkitPlayer, from, to);
        if (!event.callEvent()) {
            from = event.getFrom();
            // Paper consumes a changed from only on cancellation, and rolls back
            // without PlayerTeleportEvent or a world change.
            this.bridge$internalTeleport(new PositionMoveRotation(org.bukkit.craftbukkit.util.CraftLocation.toVec3(from), Vec3.ZERO,
                from.getYaw(), from.getPitch()), Collections.emptySet());
            DecorationOps.cancel().invoke();
            return;
        }
        // Keep the original virtual jump, including native and loader callbacks.
        DecorationOps.callsite().invoke(player);
    }

    public void handleContainerClose(net.minecraft.network.protocol.game.ServerboundContainerClosePacket packet, org.bukkit.event.inventory.InventoryCloseEvent.Reason reason) {
        this.bridge$handleContainerClose(packet, reason);
    }

    public void internalTeleport(net.minecraft.world.entity.PositionMoveRotation position, java.util.Set<net.minecraft.world.entity.Relative> relatives) {
        this.bridge$internalTeleport(position, relatives);
    }

    private static boolean arclight$areChunksLoadedForMove(net.minecraft.server.level.ServerLevel level, net.minecraft.world.phys.AABB box) {
        // Same padded rectangle as the pinned Paper helper, without Moonrise.
        int minChunkX = (net.minecraft.util.Mth.floor(box.minX - 1.0E-7) - 3) >> 4;
        int maxChunkX = (net.minecraft.util.Mth.floor(box.maxX + 1.0E-7) + 3) >> 4;
        int minChunkZ = (net.minecraft.util.Mth.floor(box.minZ - 1.0E-7) - 3) >> 4;
        int maxChunkZ = (net.minecraft.util.Mth.floor(box.maxZ + 1.0E-7) + 3) >> 4;
        var chunkSource = level.getChunkSource();
        for (int x = minChunkX; x <= maxChunkX; ++x) {
            for (int z = minChunkZ; z <= maxChunkZ; ++z) {
                if (chunkSource.getChunkNow(x, z) == null) {
                    return false;
                }
            }
        }
        return true;
    }
}
