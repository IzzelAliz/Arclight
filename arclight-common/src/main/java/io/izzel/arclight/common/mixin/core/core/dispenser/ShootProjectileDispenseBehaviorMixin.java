package io.izzel.arclight.common.mixin.core.core.dispenser;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Cancellable;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import io.izzel.arclight.common.bridge.core.entity.EntityBridge;
import io.izzel.arclight.common.mod.server.block.DispenserBlockHooks;
import io.izzel.arclight.common.mod.server.block.DispenserBlockHooks.Spawn;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior.DispenseResult;
import net.minecraft.core.dispenser.ShootProjectileDispenseBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileItem;
import net.minecraft.world.level.Level;
import org.bukkit.craftbukkit.projectiles.CraftBlockProjectileSource;
import org.bukkit.util.Vector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ShootProjectileDispenseBehavior.class)
public abstract class ShootProjectileDispenseBehaviorMixin {

    @WrapOperation(method = "execute", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ProjectileItem;asProjectile(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/Position;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/core/Direction;)Lnet/minecraft/world/entity/projectile/Projectile;"), require = 1, allow = 1)
    private Projectile arclight$projectile(ProjectileItem item, Level level, Position position, ItemStack stack, Direction direction,
            Operation<Projectile> original, BlockSource source, ItemStack dispensed, @Share("spawn") LocalRef<Spawn> selected,
            @Cancellable CallbackInfoReturnable<DispenseResult> cir) {
        var spawn = DispenserBlockHooks.prepareSpawn(source, stack, new Vector(direction.getStepX(), direction.getStepY(), direction.getStepZ()));
        if (spawn.result() != null) {
            cir.setReturnValue(spawn.result());
            return null;
        }
        if (!(spawn.item().getItem() instanceof ProjectileItem projectileItem)) {
            cir.setReturnValue(DispenserBlockHooks.redispense(source, spawn.item()));
            return null;
        }
        selected.set(spawn);
        return original.call(projectileItem, level, position, spawn.item(), direction);
    }

    @WrapOperation(method = "execute", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/projectile/Projectile;spawnProjectileUsingShoot(Lnet/minecraft/world/entity/projectile/Projectile;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;DDDFF)Lnet/minecraft/world/entity/projectile/Projectile;"), require = 1, allow = 1)
    private Projectile arclight$shoot(Projectile projectile, ServerLevel level, ItemStack stack, double x, double y, double z,
            float power, float uncertainty, Operation<Projectile> original, BlockSource source, ItemStack dispensed,
            @Share("spawn") LocalRef<Spawn> selected) {
        var spawn = selected.get();
        Vector velocity = spawn.position();
        ((EntityBridge) projectile).bridge$setProjectileSource(new CraftBlockProjectileSource(source.blockEntity()));
        return original.call(projectile, level, spawn.item(), velocity.getX(), velocity.getY(), velocity.getZ(), power, uncertainty);
    }

    @WrapWithCondition(method = "execute", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;shrink(I)V"), require = 1, allow = 1)
    private boolean arclight$consume(ItemStack stack, int amount, @Share("spawn") LocalRef<Spawn> selected) {
        return selected.get().shrink();
    }
}
