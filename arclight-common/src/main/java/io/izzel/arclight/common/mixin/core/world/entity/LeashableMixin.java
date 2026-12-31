package io.izzel.arclight.common.mixin.core.world.entity;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import io.izzel.arclight.common.bridge.core.entity.EntityBridge;
import io.izzel.arclight.mixin.Decorate;
import io.izzel.arclight.mixin.DecorationOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.storage.ValueOutput;
import org.bukkit.event.entity.EntityUnleashEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Leashable.class)
public interface LeashableMixin {

    @Decorate(method = "writeLeashData", inject = true, at = @At("HEAD"))
    private void arclight$skipRemoved(ValueOutput output, Leashable.LeashData leashData) throws Throwable {
        if (leashData != null && leashData.leashHolder != null && ((EntityBridge) leashData.leashHolder).bridge$pluginRemoved()) {
            DecorationOps.cancel().invoke();
            return;
        }
        DecorationOps.blackhole().invoke();
    }

    @Decorate(method = "restoreLeashFromSave", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;spawnAtLocation(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/ItemLike;)Lnet/minecraft/world/entity/item/ItemEntity;"))
    private static ItemEntity arclight$forceDrop(Entity instance, ServerLevel serverLevel, ItemLike itemLike) throws Throwable {
        boolean previous = instance.bridge().bridge$isForceDrops();
        instance.bridge().bridge$setForceDrops(true);
        try {
            return (ItemEntity) DecorationOps.callsite().invoke(instance, serverLevel, itemLike);
        } finally {
            instance.bridge().bridge$setForceDrops(previous);
        }
    }

    @Decorate(method = "dropLeash(Lnet/minecraft/world/entity/Entity;ZZ)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;spawnAtLocation(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/ItemLike;)Lnet/minecraft/world/entity/item/ItemEntity;"))
    private static ItemEntity arclight$forceDrop2(Entity instance, ServerLevel serverLevel, ItemLike itemLike) throws Throwable {
        boolean previous = instance.bridge().bridge$isForceDrops();
        instance.bridge().bridge$setForceDrops(true);
        try {
            return (ItemEntity) DecorationOps.callsite().invoke(instance, serverLevel, itemLike);
        } finally {
            instance.bridge().bridge$setForceDrops(previous);
        }
    }

    @ModifyExpressionValue(method = "tickLeash", at = @At(value = "INVOKE", target = "Ljava/lang/Boolean;booleanValue()Z"), require = 1, allow = 1)
    private static boolean arclight$unleashGone(boolean entityDrops, ServerLevel level, Entity entity) {
        var reason = entity.isAlive() ? EntityUnleashEvent.UnleashReason.HOLDER_GONE : EntityUnleashEvent.UnleashReason.LEASHED_GONE;
        var event = new EntityUnleashEvent(entity.bridge$getBukkitEntity(), reason, entityDrops && !entity.bridge().bridge$pluginRemoved());
        // A missing endpoint cannot remain attached, but the drop is editable.
        event.callEvent();
        return event.isDropLeash();
    }

    @WrapWithCondition(method = "tickLeash", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/server/level/ServerLevel;playSound(Lnet/minecraft/world/entity/Entity;DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;)V"), require = 1, allow = 1)
    private static boolean arclight$deferBreakSound(ServerLevel level, Entity source, double x, double y, double z, SoundEvent sound, SoundSource category) {
        return false;
    }

    @Decorate(method = "leashTooFarBehaviour", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Leashable;dropLeash()V"))
    private void arclight$distanceLeash(Leashable leashable) throws Throwable {
        if (leashable instanceof Entity entity) {
            var holder = leashable.getLeashHolder();
            var level = holder.level();
            var event = new EntityUnleashEvent(entity.bridge$getBukkitEntity(), EntityUnleashEvent.UnleashReason.DISTANCE, true);
            if (!event.callEvent()) {
                return;
            }
            boolean drop = event.isDropLeash();
            level.playSound(null, holder.getX(), holder.getY(), holder.getZ(), SoundEvents.LEAD_BREAK, SoundSource.NEUTRAL);
            if (!drop) {
                leashable.removeLeash();
                return;
            }
        }
        DecorationOps.callsite().invoke(leashable);
    }
}
