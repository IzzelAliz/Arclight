package io.izzel.arclight.common.mixin.core.core.dispenser;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Cancellable;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import io.izzel.arclight.api.ArclightPlatform;
import io.izzel.arclight.common.mod.mixins.annotation.OnlyInPlatform;
import io.izzel.arclight.common.mod.server.block.DispenserBlockHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior.DispenseResult;
import net.minecraft.core.dispenser.EmptyBucketDispenseBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.DispensibleContainerItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SolidBucketItem;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.material.FlowingFluid;
import org.bukkit.craftbukkit.util.CraftVector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EmptyBucketDispenseBehavior.class)
public abstract class EmptyBucketDispenseBehaviorMixin {

    @ModifyExpressionValue(method = "execute", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/dispenser/BlockSource;level()Lnet/minecraft/server/level/ServerLevel;"), require = 1, allow = 1)
    private ServerLevel arclight$select(ServerLevel level, BlockSource source, ItemStack dispensed,
            @Local(ordinal = 0) BlockPos target, @Local(ordinal = 0) LocalRef<DispensibleContainerItem> bucket,
            @Share(value = "item", namespace = "arclight:emptyBucket") LocalRef<ItemStack> item,
            @Cancellable CallbackInfoReturnable<DispenseResult> cir) {
        item.set(dispensed);
        var state = level.getBlockState(target);
        boolean solid = bucket.get() instanceof SolidBucketItem && level.isInWorldBounds(target) && state.isAir();
        boolean liquid = bucket.get() instanceof BucketItem container && container.getContent() instanceof FlowingFluid fluid
            && (state.isAir() || state.canBeReplaced(fluid) || state.getBlock() instanceof LiquidBlockContainer receiver
                && receiver.canPlaceLiquid(null, level, target, state, fluid.defaultFluidState()));
        // A modded container can still handle the target without vanilla fluid eligibility.
        if (solid || liquid) {
            var event = DispenserBlockHooks.prepareSpawn(source, dispensed, CraftVector.toBukkit(target));
            if (event.result() != null) {
                cir.setReturnValue(event.result());
            } else if (event.item().getItem() instanceof DispensibleContainerItem selected) {
                bucket.set(selected);
                item.set(event.item());
            } else {
                cir.setReturnValue(DispenserBlockHooks.redispense(source, event.item()));
            }
        }
        return level;
    }

    @ModifyArg(method = "execute", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/DispensibleContainerItem;checkExtraContent(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/core/BlockPos;)V"), index = 2, require = 1, allow = 1)
    private ItemStack arclight$extra(ItemStack original, @Share(value = "item", namespace = "arclight:emptyBucket") LocalRef<ItemStack> item) {
        return item.get();
    }

    @OnlyInPlatform(ArclightPlatform.FORGE)
    @Mixin(EmptyBucketDispenseBehavior.class)
    public abstract static class Forge {
        @ModifyArg(method = "execute", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/DispensibleContainerItem;emptyContents(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/BlockHitResult;Lnet/minecraft/world/item/ItemStack;)Z"), index = 4, require = 1, allow = 1)
        private ItemStack arclight$empty(ItemStack original, @Share(value = "item", namespace = "arclight:emptyBucket") LocalRef<ItemStack> item) {
            return item.get();
        }
    }

    @OnlyInPlatform(ArclightPlatform.NEOFORGE)
    @Mixin(EmptyBucketDispenseBehavior.class)
    public abstract static class NeoForge {
        @ModifyArg(method = "execute", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/DispensibleContainerItem;emptyContents(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/BlockHitResult;Lnet/minecraft/world/item/ItemStack;)Z"), index = 4, require = 1, allow = 1)
        private ItemStack arclight$empty(ItemStack original, @Share(value = "item", namespace = "arclight:emptyBucket") LocalRef<ItemStack> item) {
            return item.get();
        }
    }
}
