package io.izzel.arclight.common.mixin.core.core.dispenser;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Cancellable;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import io.izzel.arclight.common.mod.server.block.DispenserBlockHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior.DispenseResult;
import net.minecraft.core.dispenser.SpawnTNTDispenseBehavior;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.bukkit.craftbukkit.util.CraftVector;
import org.bukkit.util.Vector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SpawnTNTDispenseBehavior.class)
public abstract class SpawnTNTDispenseBehaviorMixin {

    @WrapOperation(method = "execute", at = @At(value = "NEW", target = "(Lnet/minecraft/world/level/Level;DDDLnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/entity/item/PrimedTnt;"), require = 1, allow = 1)
    private PrimedTnt arclight$prime(Level level, double x, double y, double z, LivingEntity owner, Operation<PrimedTnt> original,
            BlockSource source, ItemStack stack, @Share("shrink") LocalBooleanRef shrink,
            @Share("position") LocalRef<Vector> position, @Cancellable CallbackInfoReturnable<DispenseResult> cir) {
        var spawn = DispenserBlockHooks.prepareSpawn(source, stack, new Vector(x, y, z));
        if (spawn.result() != null) {
            cir.setReturnValue(spawn.result());
            return null;
        }
        shrink.set(spawn.shrink());
        Vector pos = spawn.position();
        position.set(pos);
        return original.call(level, pos.getX(), pos.getY(), pos.getZ(), owner);
    }

    @ModifyArg(method = "execute", index = 2, at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;gameEvent(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/core/Holder;Lnet/minecraft/core/BlockPos;)V"), require = 1, allow = 1)
    private BlockPos arclight$eventPosition(BlockPos target, @Share("position") LocalRef<Vector> position) {
        return CraftVector.toBlockPos(position.get());
    }

    @WrapWithCondition(method = "execute", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;shrink(I)V"), require = 1, allow = 1)
    private boolean arclight$consume(ItemStack stack, int amount, @Share("shrink") LocalBooleanRef shrink) {
        return shrink.get();
    }
}
