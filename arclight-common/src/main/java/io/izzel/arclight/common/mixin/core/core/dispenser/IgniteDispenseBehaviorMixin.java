package io.izzel.arclight.common.mixin.core.core.dispenser;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Cancellable;
import io.izzel.arclight.common.mod.server.block.DispenserBlockHooks;
import io.izzel.arclight.common.mod.server.block.DispenserBlockHooks.Ignition;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.dispenser.DispenseBehavior.DispenseResult;
import net.minecraft.core.dispenser.IgniteDispenseBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.bukkit.craftbukkit.event.CraftEventFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(IgniteDispenseBehavior.class)
public abstract class IgniteDispenseBehaviorMixin {

    @WrapOperation(method = "execute", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/dispenser/IgniteDispenseBehavior;tryIgnite(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;Lnet/minecraft/world/level/block/state/BlockState;)Z"), require = 1, allow = 1)
    private boolean arclight$ignite(ItemStack item, ServerLevel level, BlockPos pos, Direction facing, BlockState state,
            Operation<Boolean> original, BlockSource source, ItemStack dispensed, @Cancellable CallbackInfoReturnable<DispenseResult> cir) {
        Ignition previous = DispenserBlockHooks.ignition;
        Ignition ignition = new Ignition(source, pos, dispensed, (DispenseBehavior) (Object) this);
        DispenserBlockHooks.ignition = ignition;
        try {
            boolean success = original.call(item, level, pos, facing, state);
            if (ignition.result != null) {
                cir.setReturnValue(ignition.result);
            }
            return success;
        } finally {
            DispenserBlockHooks.ignition = previous;
        }
    }

    @Inject(method = "tryIgniteExplosiveEntities", at = @At(value = "INVOKE", target = "Ljava/util/List;getFirst()Ljava/lang/Object;"), cancellable = true, require = 1, allow = 1)
    private static void arclight$explosive(CallbackInfoReturnable<Boolean> cir) {
        Ignition ignition = DispenserBlockHooks.ignition;
        if (ignition != null && !ignition.dispense()) {
            // Stop the outer helper from trying to light the block as well.
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "tryIgnite", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/BaseFireBlock;getState(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"), cancellable = true, require = 1, allow = 1)
    private static void arclight$placeFire(CallbackInfoReturnable<Boolean> cir) {
        Ignition ignition = DispenserBlockHooks.ignition;
        if (ignition == null) return;
        if (!ignition.dispense()) {
            cir.setReturnValue(false);
        } else if (CraftEventFactory.callBlockIgniteEvent(ignition.source.level(), ignition.pos, ignition.source.pos()).isCancelled()) {
            // Only the fire placement was vetoed; the tool still takes damage.
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "tryIgnite", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;setValue(Lnet/minecraft/world/level/block/state/properties/Property;Ljava/lang/Comparable;)Ljava/lang/Object;"), cancellable = true, require = 1, allow = 1)
    private static void arclight$light(CallbackInfoReturnable<Boolean> cir) {
        Ignition ignition = DispenserBlockHooks.ignition;
        if (ignition != null && !ignition.dispense()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "tryIgnite", at = {
        @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/TntBlock;prime(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;)Z"),
        @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;onCaughtFire(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;Lnet/minecraft/world/entity/LivingEntity;)Z"),
        @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;onCaughtFire(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;)Z")
    }, require = 1, allow = 1)
    private static void arclight$targetTnt(ItemStack item, ServerLevel level, BlockPos pos, Direction facing, BlockState state,
            CallbackInfoReturnable<Boolean> cir) {
        Ignition ignition = DispenserBlockHooks.ignition;
        if (ignition != null && state.getBlock() instanceof TntBlock) {
            ignition.priming = true;
        }
    }
}
