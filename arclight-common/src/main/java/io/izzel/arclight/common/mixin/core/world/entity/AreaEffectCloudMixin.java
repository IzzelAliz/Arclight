package io.izzel.arclight.common.mixin.core.world.entity;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.izzel.arclight.common.bridge.core.world.entity.AreaEffectCloudBridge;
import io.izzel.arclight.common.bridge.core.world.entity.LivingEntityBridge;
import io.izzel.arclight.mixin.Decorate;
import io.izzel.arclight.mixin.DecorationOps;
import io.izzel.arclight.mixin.Local;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.bukkit.craftbukkit.entity.CraftLivingEntity;
import org.bukkit.craftbukkit.event.CraftEventFactory;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.event.entity.EntityRemoveEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Stream;

@Mixin(AreaEffectCloud.class)
public abstract class AreaEffectCloudMixin extends EntityMixin implements AreaEffectCloudBridge {

    // @formatter:off
    @Shadow @Final private Map<Entity, Integer> victims;
    @Shadow @Nullable public abstract LivingEntity getOwner();
    @Shadow private int duration;
    @Shadow private int durationOnUse;
    @Shadow private float radiusOnUse;
    @Shadow public int waitTime;
    // @formatter:on

    @Override
    public void bridge$inactiveTick() {
        super.bridge$inactiveTick();
        if (this.duration != AreaEffectCloud.INFINITE_DURATION && this.tickCount - this.waitTime >= this.duration) {
            this.discard(EntityRemoveEvent.Cause.DESPAWN);
        }
    }

    @SuppressWarnings("unchecked")
    @Decorate(method = "serverTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"))
    private List<LivingEntity> arclight$effectApply(Level instance, Class<LivingEntity> cl, AABB aabb,
                                                    @Local(ordinal = 0) float radius,
                                                    @Local(ordinal = -1) List<MobEffectInstance> effects) throws Throwable {
        var entities = (List<LivingEntity>) DecorationOps.callsite().invoke(instance, cl, aabb);
        return this.arclight$selectTargets(entities, radius, effects);
    }

    @Unique
    private List<LivingEntity> arclight$selectTargets(List<LivingEntity> entities, float radius, List<MobEffectInstance> effects) {
        if (entities.isEmpty()) {
            return entities;
        }
        // Preview per-use costs without mutating the cloud before the event.
        float walkRadius = radius;
        int walkDuration = this.duration;
        final var affected = new ArrayList<org.bukkit.entity.LivingEntity>();
        for (var entity : entities) {
            if (this.victims.containsKey(entity) || !entity.isAffectedByPotions() || effects.stream().noneMatch(entity::canBeAffected)) {
                continue;
            }
            double dx = entity.getX() - this.getX();
            double dz = entity.getZ() - this.getZ();
            if (dx * dx + dz * dz <= walkRadius * walkRadius) {
                affected.add((org.bukkit.entity.LivingEntity) entity.bridge$getBukkitEntity());
                if (this.radiusOnUse != 0.0F) {
                    walkRadius += this.radiusOnUse;
                    if (walkRadius < 0.5F) {
                        break;
                    }
                }
                if (this.durationOnUse != 0 && walkDuration != AreaEffectCloud.INFINITE_DURATION) {
                    walkDuration += this.durationOnUse;
                    if (walkDuration <= 0) {
                        break;
                    }
                }
            }
        }
        var event = CraftEventFactory.callAreaEffectCloudApplyEvent((AreaEffectCloud) (Object) this, affected);
        if (event.isCancelled()) {
            return List.of();
        }
        var result = new ArrayList<LivingEntity>(event.getAffectedEntities().size());
        for (var target : event.getAffectedEntities()) {
            if (target instanceof CraftLivingEntity living) {
                result.add(living.getHandle());
            }
        }
        return result;
    }

    // The event list is authoritative. Skip only the repeated eligibility checks;
    // vanilla still records victims, applies effects and charges each actual use.
    @WrapOperation(method = "serverTick", at = @At(value = "INVOKE", target = "Ljava/util/Map;containsKey(Ljava/lang/Object;)Z"))
    private boolean arclight$approvedVictim(Map<?, ?> victims, Object entity, Operation<Boolean> original) {
        return false;
    }

    @WrapOperation(method = "serverTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isAffectedByPotions()Z"))
    private boolean arclight$approvedPotionTarget(LivingEntity entity, Operation<Boolean> original) {
        return true;
    }

    @WrapOperation(method = "serverTick", at = @At(value = "INVOKE", target = "Ljava/util/stream/Stream;noneMatch(Ljava/util/function/Predicate;)Z"))
    private boolean arclight$approvedEffects(Stream<?> effects, Predicate<?> predicate, Operation<Boolean> original) {
        return false;
    }

    // The third double is the squared distance, read only by the eligibility branch.
    @ModifyVariable(method = "serverTick", at = @At("LOAD"), ordinal = 2, require = 1, allow = 1)
    private double arclight$approvedDistance(double distanceSquared) {
        return 0.0D;
    }

    @Decorate(method = "serverTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean arclight$effectCause(LivingEntity instance, MobEffectInstance mobEffectInstance, Entity entity) throws Throwable {
        ((LivingEntityBridge) instance).bridge$pushEffectCause(EntityPotionEffectEvent.Cause.AREA_EFFECT_CLOUD);
        return (boolean) DecorationOps.callsite().invoke(instance, mobEffectInstance, entity);
    }

    @Inject(method = "serverTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/AreaEffectCloud;discard()V"))
    private void arclight$discard(CallbackInfo ci) {
        this.bridge$pushEntityRemoveCause(EntityRemoveEvent.Cause.DESPAWN);
    }
}
