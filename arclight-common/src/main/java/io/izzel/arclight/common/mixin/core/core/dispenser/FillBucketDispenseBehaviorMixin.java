package io.izzel.arclight.common.mixin.core.core.dispenser;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Cancellable;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.minecraft.core.BlockPos;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.dispenser.DispenseBehavior.DispenseResult;
import net.minecraft.core.dispenser.FillBucketDispenseBehavior;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.state.BlockState;
import org.bukkit.craftbukkit.event.CraftEventFactory;
import org.bukkit.craftbukkit.util.DummyLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FillBucketDispenseBehavior.class)
public abstract class FillBucketDispenseBehaviorMixin {

    @WrapOperation(method = "execute", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/BucketPickup;pickupBlock(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Lnet/minecraft/world/item/ItemStack;"), require = 1, allow = 1)
    private ItemStack arclight$preview(BucketPickup pickup, LivingEntity actor, LevelAccessor level, BlockPos target, BlockState state,
            Operation<ItemStack> original, BlockSource source, ItemStack dispensed,
            @Share("pickup") LocalRef<Operation<ItemStack>> pending, @Cancellable CallbackInfoReturnable<DispenseResult> cir) {
        ItemStack preview = pickup.pickupBlock(actor, DummyLevelAccessor.INSTANCE, target, state);
        if (preview.isEmpty()) {
            return preview;
        }
        DispenseResult result = CraftEventFactory.handleBlockDispenseEvent(source, target, dispensed, (DispenseBehavior) (Object) this);
        if (result != null) {
            cir.setReturnValue(result);
        } else {
            pending.set(original);
        }
        return preview;
    }

    // Let the native sound and FLUID_PICKUP run before the real pickup and remainder conversion.
    @Inject(method = "execute", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
        target = "Lnet/minecraft/world/level/LevelAccessor;gameEvent(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/core/Holder;Lnet/minecraft/core/BlockPos;)V"), require = 1, allow = 1)
    private void arclight$pickup(CallbackInfoReturnable<DispenseResult> cir,
            @Share("pickup") LocalRef<Operation<ItemStack>> pending, @Local BucketPickup pickup,
            @Local LevelAccessor level, @Local BlockPos target, @Local BlockState state,
            @Local(ordinal = 1) LocalRef<ItemStack> result) {
        result.set(pending.get().call(pickup, null, level, target, state));
    }
}
