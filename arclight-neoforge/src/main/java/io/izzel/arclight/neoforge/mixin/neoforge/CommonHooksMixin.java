package io.izzel.arclight.neoforge.mixin.neoforge;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import io.izzel.arclight.common.bridge.core.commands.CommandContextBridge;
import io.izzel.arclight.common.bridge.core.world.level.WorldBridge;
import io.izzel.arclight.common.mod.server.event.EntityEventHandler;
import io.izzel.arclight.common.mod.util.ArclightCaptures;
import io.izzel.arclight.mixin.Decorate;
import io.izzel.arclight.mixin.DecorationOps;
import io.izzel.arclight.neoforge.mod.util.BlockDropsScope;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.server.permissions.PermissionSetSupplier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.event.block.BlockBreakEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Set;
import net.minecraft.world.item.crafting.RecipeMap;
import net.minecraft.world.item.crafting.RecipeType;
import io.izzel.arclight.neoforge.mod.util.RecipeContentSubscriptions;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CommonHooks.class)
public abstract class CommonHooksMixin {

    @ModifyExpressionValue(method = "canUseEntitySelectors(Lnet/minecraft/server/permissions/PermissionSetSupplier;)Z",
        remap = false, require = 1, allow = 1,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/server/permissions/PermissionSetSupplier;permissions()Lnet/minecraft/server/permissions/PermissionSet;"))
    private static PermissionSet arclight$selectorPermissions(PermissionSet permissions, PermissionSetSupplier context) {
        return CommandContextBridge.selectorPermissions(permissions, context);
    }

    // Neo has already accepted the toss and cleared captureDrops before this callsite.
    @Decorate(method = "onPlayerTossEvent", remap = false, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private static boolean arclight$playerTossBeforeAdd(net.minecraft.world.level.Level level, Entity entity,
            net.minecraft.world.entity.player.Player player, ItemStack stack, boolean thrownFromHand, net.minecraft.util.Prediction prediction) throws Throwable {
        if (!((io.izzel.arclight.common.bridge.core.world.entity.player.PlayerBridge) player)
            .bridge$callDropItemEvent((ItemEntity) entity, thrownFromHand)) {
            // Returning false alone would be discarded by the native helper; return null from it.
            return (boolean) DecorationOps.cancel().invoke((ItemEntity) null);
        }
        return (boolean) DecorationOps.callsite().invoke(level, entity);
    }

    @Inject(method = "sendRecipes", remap = false, at = @At("RETURN"))
    private static void arclight$rememberRecipeContentTypes(ServerPlayer player, Set<RecipeType<?>> types,
                                                           RecipeMap recipes, CallbackInfo ci) {
        RecipeContentSubscriptions.capture(player, types);
    }


    private static Deque<BlockDropsScope> arclight$blockDropsScopes = new ArrayDeque<>();

    @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(
        method = "onPlaceItemIntoWorld(Lnet/minecraft/world/item/context/UseOnContext;)Lnet/minecraft/world/InteractionResult;",
        remap = false,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;awardStat(Lnet/minecraft/stats/Stat;)V"),
        require = 1, expect = 1, allow = 1)
    private static void arclight$deferBonemealStat(net.minecraft.world.entity.player.Player player,
            net.minecraft.stats.Stat<?> stat, Operation<Void> original) {
        io.izzel.arclight.common.mod.util.TreeCapture.award(
            player, () -> original.call(player, stat));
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
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;applyComponents(Lnet/minecraft/core/component/DataComponentMap;)V", ordinal = 1, shift = At.Shift.AFTER),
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

    @Decorate(method = "onLivingDrops", remap = false, at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/event/entity/living/LivingDropsEvent;isCanceled()Z"))
    private static boolean arclight$monitorLivingDrops(LivingDropsEvent instance) throws Throwable {
        instance.setCanceled(EntityEventHandler.monitorLivingDrops(instance.getEntity(), instance.getSource(), (List<ItemEntity>) instance.getDrops(), instance.isCanceled()));
        return (boolean) DecorationOps.callsite().invoke(instance);
    }

    @WrapMethod(method = "handleBlockDrops", remap = false)
    private static void arclight$handleBlockDrops(ServerLevel level, BlockPos pos, BlockState state, BlockEntity blockEntity, List<ItemEntity> drops, Entity breaker, ItemStack tool, Operation<Void> original) {
        Deque<BlockDropsScope> scopes = arclight$blockDropsScopes;
        BlockDropsScope scope = new BlockDropsScope(level, arclight$getBlockBreakContext(level, pos, breaker));
        scopes.push(scope);
        try {
            original.call(level, pos, state, blockEntity, drops, breaker, tool);
        } finally {
            if (scopes.peek() == scope) {
                scopes.pop();
            } else {
                scopes.removeFirstOccurrence(scope);
            }
            if (scopes.isEmpty()) {
                arclight$blockDropsScopes = new ArrayDeque<>();
            }
        }
    }

    @Decorate(method = "handleBlockDrops", remap = false, at = @At(value = "INVOKE", target = "Lnet/neoforged/bus/api/IEventBus;post(Lnet/neoforged/bus/api/Event;)Lnet/neoforged/bus/api/Event;"))
    private static Event arclight$bridgeBlockDropsEvent(IEventBus bus, Event event) throws Throwable {
        BlockDropsScope scope = arclight$currentBlockDropsScope();
        if (scope != null && scope.context() != null && event instanceof BlockDropsEvent drops) {
            drops.setDroppedExperience(scope.context().getEvent().getExpToDrop());
        }
        if (event instanceof BlockDropsEvent drops && drops.getBreaker() == null
            && ArclightCaptures.shouldSuppressVanillaBlockBreakExperience(drops.getLevel(), drops.getPos())) {
            drops.setDroppedExperience(0);
        }
        Event result = (Event) DecorationOps.callsite().invoke(bus, event);
        if (scope != null && scope.context() != null && event instanceof BlockDropsEvent drops) {
            scope.capture(drops.getDrops());
        }
        return result;
    }

    @Decorate(method = "handleBlockDrops", remap = false, at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private static boolean arclight$captureBlockDrops(ServerLevel level, Entity entity) throws Throwable {
        BlockDropsScope scope = arclight$currentBlockDropsScope();
        if (scope != null && scope.context() != null && scope.level() == level && entity instanceof ItemEntity itemEntity && scope.consume(itemEntity)) {
            return scope.context().getBlockDrops().add(itemEntity);
        }
        if (entity instanceof ItemEntity drop && ((WorldBridge) level).bridge$capturePlacementDrop(drop)) {
            return true;
        }
        return (boolean) DecorationOps.callsite().invoke(level, entity);
    }
    private static ArclightCaptures.BlockBreakEventContext arclight$getBlockBreakContext(ServerLevel level, BlockPos pos, Entity breaker) {
        if (!(breaker instanceof ServerPlayer player) || ArclightCaptures.blockBreakEventStack.empty()) {
            return null;
        }
        ArclightCaptures.BlockBreakEventContext context = ArclightCaptures.blockBreakEventStack.peek();
        BlockBreakEvent event = context.getEvent();
        if (event.getPlayer().getUniqueId().equals(player.getUUID())
            && ((CraftWorld) event.getBlock().getWorld()).getHandle() == level
            && event.getBlock().getX() == pos.getX()
            && event.getBlock().getY() == pos.getY()
            && event.getBlock().getZ() == pos.getZ()) {
            return context;
        }
        return null;
    }

    private static BlockDropsScope arclight$currentBlockDropsScope() {
        Deque<BlockDropsScope> scopes = arclight$blockDropsScopes;
        return scopes.isEmpty() ? null : scopes.peek();
    }

}
