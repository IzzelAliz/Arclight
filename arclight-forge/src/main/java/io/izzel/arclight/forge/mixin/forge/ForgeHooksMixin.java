package io.izzel.arclight.forge.mixin.forge;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import io.izzel.arclight.common.bridge.core.commands.CommandContextBridge;
import io.izzel.arclight.common.bridge.core.world.level.WorldBridge;
import io.izzel.arclight.common.mod.plugin.messaging.PacketRecorder;
import io.izzel.arclight.common.mod.util.ArclightCaptures;
import io.izzel.arclight.forge.mod.event.BlockBreakEventDispatcher;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.server.permissions.PermissionSetSupplier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.util.Result;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.eventbus.api.bus.CancellableEventBus;
import net.minecraftforge.eventbus.internal.Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

@Mixin(ForgeHooks.class)
public class ForgeHooksMixin {

    @ModifyExpressionValue(method = "canUseEntitySelectors(Lnet/minecraft/server/permissions/PermissionSetSupplier;)Z",
        remap = false, require = 1, allow = 1,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/server/permissions/PermissionSetSupplier;permissions()Lnet/minecraft/server/permissions/PermissionSet;"))
    private static PermissionSet arclight$selectorPermissions(PermissionSet permissions, PermissionSetSupplier context) {
        return CommandContextBridge.selectorPermissions(permissions, context);
    }

    @io.izzel.arclight.mixin.Decorate(
        method = "onPlayerTossEvent(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/item/ItemEntity;)Lnet/minecraft/world/entity/item/ItemEntity;",
        remap = false, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"),
        require = 1, allow = 1)
    private static boolean arclight$playerTossBeforeAdd(net.minecraft.world.level.Level level,
            net.minecraft.world.entity.Entity entity, net.minecraft.world.entity.player.Player player,
            net.minecraft.world.entity.item.ItemEntity originalItem) throws Throwable {
        var bridge = (io.izzel.arclight.common.bridge.core.world.entity.player.PlayerBridge) player;
        if (!bridge.bridge$callDropItemEvent((net.minecraft.world.entity.item.ItemEntity) entity, bridge.bridge$dropFromHand())) {
            return (boolean) io.izzel.arclight.mixin.DecorationOps.cancel().invoke((net.minecraft.world.entity.item.ItemEntity) null);
        }
        return (boolean) io.izzel.arclight.mixin.DecorationOps.callsite().invoke(level, entity);
    }

    @WrapOperation(method = "onPlaceItemIntoWorld(Lnet/minecraft/world/item/context/UseOnContext;)Lnet/minecraft/world/InteractionResult;", remap = false,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/Item;useOn(Lnet/minecraft/world/item/context/UseOnContext;)Lnet/minecraft/world/InteractionResult;"),
        require = 1, allow = 1)
    private static InteractionResult arclight$capturePlacementDrops(Item item, UseOnContext context, Operation<InteractionResult> original,
            @Share("placementDrops") LocalRef<List<ItemEntity>> drops) {
        WorldBridge world = (WorldBridge) context.getLevel();
        drops.set(new ArrayList<>());
        var previousDrops = world.bridge$swapPlacementDrops(drops.get());
        try {
            return original.call(item, context);
        } finally {
            world.bridge$swapPlacementDrops(previousDrops);
        }
    }

    @ModifyExpressionValue(method = "onPlaceItemIntoWorld(Lnet/minecraft/world/item/context/UseOnContext;)Lnet/minecraft/world/InteractionResult;", remap = false,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/InteractionResult;consumesAction()Z"),
        require = 1, allow = 1)
    private static boolean arclight$releaseUnconsumedDrops(boolean consumed, UseOnContext context,
            @Share("placementDrops") LocalRef<List<ItemEntity>> drops) {
        if (!consumed) ((WorldBridge) context.getLevel()).bridge$commitPlacementDrops(drops.get());
        return consumed;
    }

    @Inject(method = "onPlaceItemIntoWorld(Lnet/minecraft/world/item/context/UseOnContext;)Lnet/minecraft/world/InteractionResult;", remap = false,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;setItemInHand(Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/item/ItemStack;)V", ordinal = 1, shift = At.Shift.AFTER),
        require = 1, allow = 1)
    private static void arclight$commitPlacementDrops(UseOnContext context, CallbackInfoReturnable<InteractionResult> cir,
            @Share("placementDrops") LocalRef<List<ItemEntity>> drops) {
        ((WorldBridge) context.getLevel()).bridge$commitPlacementDrops(drops.get());
    }

    @Inject(method = "onPlaceItemIntoWorld", remap = false, at = @At("HEAD"))
    private static void arclight$captureHand(UseOnContext context, CallbackInfoReturnable<InteractionResult> cir) {
        ArclightCaptures.capturePlaceEventHand(context.getHand());
    }

    @Inject(method = "onPlaceItemIntoWorld", remap = false, at = @At("RETURN"))
    private static void arclight$removeHand(UseOnContext context, CallbackInfoReturnable<InteractionResult> cir) {
        ArclightCaptures.getPlaceEventHand(InteractionHand.MAIN_HAND);
    }

    @Inject(method = "onCustomPayload(Lnet/minecraftforge/event/network/CustomPayloadEvent;)Z", at = @At("RETURN"))
    private static void arclight$recordUnknown(CustomPayloadEvent event, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ()) {
            ((io.izzel.arclight.common.bridge.bukkit.MessengerBridge) org.bukkit.Bukkit.getMessenger()).arclight$getPacketRecorder().recordUnknown(event.getChannel());
        }
    }

    @WrapOperation(method = "onBlockBreakEvent", remap = false,
        at = @At(value = "INVOKE", target = "Lnet/minecraftforge/eventbus/api/bus/CancellableEventBus;fire(Lnet/minecraftforge/eventbus/internal/Event;)Lnet/minecraftforge/eventbus/internal/Event;"))
    private static Event arclight$blockBreak(CancellableEventBus<BlockEvent.BreakEvent> bus, Event event, Operation<Event> original) {
        var breakEvent = (BlockEvent.BreakEvent) event;
        // fire discards the cancellation returned by Forge listeners.
        boolean cancelled = bus.post(breakEvent);
        cancelled = BlockBreakEventDispatcher.onBreakBlock(breakEvent, cancelled || breakEvent.getResult().isDenied());
        breakEvent.setResult(cancelled ? Result.DENY : Result.ALLOW);
        return breakEvent;
    }

    @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(
        method = "onPlaceItemIntoWorld(Lnet/minecraft/world/item/context/UseOnContext;)Lnet/minecraft/world/InteractionResult;",
        remap = false,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;awardStat(Lnet/minecraft/stats/Stat;)V"),
        require = 1, allow = 1)
    private static void arclight$deferBonemealStat(net.minecraft.world.entity.player.Player player,
            net.minecraft.stats.Stat<?> stat, com.llamalad7.mixinextras.injector.wrapoperation.Operation<Void> original) {
        io.izzel.arclight.common.mod.util.TreeCapture.award(player, () -> original.call(player, stat));
    }
}
