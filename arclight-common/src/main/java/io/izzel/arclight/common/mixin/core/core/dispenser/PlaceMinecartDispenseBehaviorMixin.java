package io.izzel.arclight.common.mixin.core.core.dispenser;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Cancellable;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import io.izzel.arclight.common.mod.server.block.DispenserBlockHooks;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior.DispenseResult;
import net.minecraft.core.dispenser.PlaceMinecartDispenseBehavior;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.bukkit.util.Vector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlaceMinecartDispenseBehavior.class)
public abstract class PlaceMinecartDispenseBehaviorMixin {

    @WrapOperation(method = "execute", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/vehicle/minecart/AbstractMinecart;createMinecart(Lnet/minecraft/world/level/Level;DDDLnet/minecraft/world/entity/EntitySpawnReason;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/world/entity/vehicle/minecart/AbstractMinecart;"), require = 1, allow = 1)
    private AbstractMinecart arclight$minecart(Level level, double x, double y, double z, EntitySpawnReason reason,
            ItemStack stack, Player player, Operation<AbstractMinecart> original, BlockSource source,
            @Share("shrink") LocalBooleanRef shrink, @Cancellable CallbackInfoReturnable<DispenseResult> cir) {
        var spawn = DispenserBlockHooks.prepareSpawn(source, stack, new Vector(x, y, z));
        if (spawn.result() != null) {
            cir.setReturnValue(spawn.result());
            return null;
        }
        shrink.set(spawn.shrink());
        Vector pos = spawn.position();
        return original.call(level, pos.getX(), pos.getY(), pos.getZ(), reason, spawn.item(), player);
    }

    @ModifyExpressionValue(method = "execute", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"), require = 1, allow = 1)
    private boolean arclight$added(boolean added, @Share("shrink") LocalBooleanRef shrink) {
        if (!added) {
            shrink.set(false);
        }
        return added;
    }

    @WrapWithCondition(method = "execute", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;shrink(I)V"), require = 1, allow = 1)
    private boolean arclight$consume(ItemStack stack, int amount, @Share("shrink") LocalBooleanRef shrink) {
        return shrink.get();
    }
}
