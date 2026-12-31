package io.izzel.arclight.common.mixin.core.core.dispenser;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Cancellable;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import io.izzel.arclight.api.ArclightPlatform;
import io.izzel.arclight.common.mod.mixins.annotation.OnlyInPlatform;
import io.izzel.arclight.common.mod.server.block.DispenserBlockHooks;
import io.izzel.arclight.common.mod.server.block.DispenserBlockHooks.Spawn;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior.DispenseResult;
import net.minecraft.core.dispenser.PlaceBoatDispenseBehavior;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.level.Level;
import org.bukkit.util.Vector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlaceBoatDispenseBehavior.class)
public abstract class PlaceBoatDispenseBehaviorMixin {

    @OnlyInPlatform({ArclightPlatform.VANILLA, ArclightPlatform.FABRIC})
    @Mixin(PlaceBoatDispenseBehavior.class)
    public abstract static class BeforeCreate {

        @WrapOperation(method = "execute", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/EntityType;create(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/EntitySpawnReason;)Lnet/minecraft/world/entity/Entity;"), require = 1, allow = 1)
        private Entity arclight$create(EntityType<?> type, Level level, EntitySpawnReason reason, Operation<Entity> original,
                BlockSource source, ItemStack stack, @Local(ordinal = 1) double x, @Local(ordinal = 2) double y,
                @Local(ordinal = 3) double z, @Local(ordinal = 4) double offset,
                @Share(value = "spawn", namespace = "arclight:boat") LocalRef<Spawn> selected,
                @Cancellable CallbackInfoReturnable<DispenseResult> cir) {
            Spawn spawn = DispenserBlockHooks.prepareSpawn(source, stack, new Vector(x, y + offset, z));
            if (spawn.result() != null) {
                cir.setReturnValue(spawn.result());
                return null;
            }
            EntityType<?> replacement = TypedEntityData.getType(spawn.item());
            if (replacement == null) {
                cir.setReturnValue(DispenserBlockHooks.redispense(source, spawn.item()));
                return null;
            }
            selected.set(spawn);
            return original.call(replacement, level, reason);
        }
    }

    // Forge and NeoForge need the candidate boat for fluid checks. Skip NeoForge's first positioning.
    @WrapOperation(method = "execute", slice = @Slice(from = @At(value = "INVOKE", ordinal = 0,
        target = "Lnet/minecraft/server/level/ServerLevel;getFluidState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/material/FluidState;")),
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/vehicle/boat/AbstractBoat;setInitialPos(DDD)V"), require = 1, allow = 1)
    private void arclight$position(AbstractBoat boat, double x, double y, double z, Operation<Void> original,
            BlockSource source, ItemStack stack, @Local(ordinal = 0) LocalRef<AbstractBoat> candidate,
            @Local(ordinal = 0) Direction direction, @Local(ordinal = 2) double initialY, @Share("shrink") LocalBooleanRef shrink,
            @Share(value = "spawn", namespace = "arclight:boat") LocalRef<Spawn> selected,
            @Cancellable CallbackInfoReturnable<DispenseResult> cir) {
        Spawn spawn = selected.get();
        if (spawn == null) {
            spawn = DispenserBlockHooks.prepareSpawn(source, stack, new Vector(x, y, z));
            if (spawn.result() != null) {
                cir.setReturnValue(spawn.result());
                return;
            }
            selected.set(spawn);
            EntityType<?> type = TypedEntityData.getType(spawn.item());
            if (type == null) {
                cir.setReturnValue(DispenserBlockHooks.redispense(source, spawn.item()));
                return;
            }
            // NeoForge already applied the original stack. Do not overlay edits on that entity.
            boolean configured = ArclightPlatform.current() == ArclightPlatform.NEOFORGE;
            if (!spawn.shrink() && (configured || type != boat.getType())) {
                if (!(type.create(source.level(), EntitySpawnReason.DISPENSER) instanceof AbstractBoat edited)) {
                    cir.setReturnValue(DispenseResult.failure());
                    return;
                }
                if (configured) {
                    edited.setInitialPos(x, initialY, z);
                    EntityType.<AbstractBoat>createDefaultStackConfig(source.level(), spawn.item(), null).apply(edited);
                }
                edited.setYRot(direction.toYRot());
                candidate.set(edited);
                boat = edited;
            }
        }
        shrink.set(spawn.shrink());
        Vector pos = spawn.position();
        original.call(boat, pos.getX(), pos.getY(), pos.getZ());
    }

    @ModifyArg(method = "execute", index = 1, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/EntityType;createDefaultStackConfig(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/entity/PostSpawnProcessor;"), require = 1, allow = 1)
    private ItemStack arclight$configure(ItemStack stack,
            @Share(value = "spawn", namespace = "arclight:boat") LocalRef<Spawn> selected) {
        return selected.get() == null ? stack : selected.get().item();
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
