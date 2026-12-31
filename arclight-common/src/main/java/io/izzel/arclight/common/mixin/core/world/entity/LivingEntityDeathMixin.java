package io.izzel.arclight.common.mixin.core.world.entity;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.izzel.arclight.common.bridge.core.world.entity.DeathEventBridge;
import io.izzel.arclight.common.bridge.core.world.entity.monster.CreeperBridge;
import io.izzel.arclight.mixin.Decorate;
import io.izzel.arclight.mixin.DecorationOps;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import org.bukkit.craftbukkit.CraftSound;
import org.bukkit.event.entity.EntityDeathEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LivingEntityDeathMixin implements DeathEventBridge {
    @Shadow protected boolean dead;
    @Shadow protected abstract SoundEvent getDeathSound();
    @Shadow protected abstract float getSoundVolume();
    @Shadow public abstract float getVoicePitch();
    @org.spongepowered.asm.mixin.gen.Invoker("playSecondaryHurtSound")
    protected abstract void arclight$playSecondaryHurtSound(DamageSource source);
    @Shadow protected abstract void dropAllDeathLoot(ServerLevel level, DamageSource source);
    @Unique private EntityDeathEvent arclight$deathEvent;
    @Unique private boolean silentDeath; // Paper added
    @Unique private boolean arclight$fullDeathSound;
    @Unique private boolean arclight$deathLootMoved;
    @Unique private List<ItemEntity> arclight$skulls;
    @Unique private Creeper arclight$skullSource;
    @Unique private final List<Runnable> arclight$deathChanges = new ArrayList<>();

    @Override
    public void bridge$resetDeathEvent() {
        this.arclight$deathEvent = null;
        this.arclight$deathChanges.clear();
    }

    @Override
    public boolean bridge$deathCancelled() {
        return this.arclight$deathEvent != null && this.arclight$deathEvent.isCancelled();
    }

    @Override
    public boolean bridge$deathLootMoved() {
        return this.arclight$deathLootMoved;
    }

    @Override
    public void bridge$collectSkulls(ServerLevel level, DamageSource source, Collection<ItemEntity> drops) {
        if (!this.arclight$deathLootMoved || !(source.getEntity() instanceof Creeper creeper)
                || !((CreeperBridge) creeper).bridge$canDropSkull(level)) return;
        LivingEntity victim = (LivingEntity) (Object) this;
        this.arclight$skullSource = creeper;
        List<ItemEntity> skulls = this.arclight$skulls = new ArrayList<>();
        victim.dropFromLootTable(level, source, false, BuiltInLootTables.CHARGED_CREEPER, stack -> {
            if (stack.isEmpty() || stack.isBroken()) return;
            ItemEntity item = new ItemEntity(level, victim.getX(), victim.getY(), victim.getZ(), stack);
            item.setDefaultPickUpDelay();
            skulls.add(item);
            drops.add(item);
        });
    }

    @Override
    public Consumer<ItemEntity> bridge$deliverDeathDrops(Consumer<ItemEntity> action) {
        List<ItemEntity> skulls = this.arclight$skulls;
        if (skulls == null || skulls.isEmpty()) return action;
        CreeperDeathAccessor creeper = (CreeperDeathAccessor) this.arclight$skullSource;
        return item -> {
            action.accept(item);
            // Only a retained original drop consumes the creeper's one skull.
            for (ItemEntity skull : skulls) {
                if (skull == item) {
                    creeper.arclight$droppedSkulls(true);
                    break;
                }
            }
        };
    }

    @Override
    public void bridge$setSilentDeath(boolean silent) {
        this.silentDeath = silent;
    }

    @Override
    public void bridge$deferDeathChange(Runnable action) {
        this.arclight$deathChanges.add(action);
    }

    @Override
    public void bridge$prepareDeathEvent(EntityDeathEvent event) {
        LivingEntity self = (LivingEntity) (Object) this;
        event.setReviveHealth(event.getEntity().getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH).getValue());
        event.setShouldPlayDeathSound(!this.silentDeath && !self.isSilent());
        SoundEvent sound = this.getDeathSound();
        event.setDeathSound(sound == null ? null : CraftSound.minecraftToBukkit(sound));
        event.setDeathSoundCategory(org.bukkit.SoundCategory.valueOf(self.getSoundSource().name()));
        event.setDeathSoundVolume(this.getSoundVolume());
        event.setDeathSoundPitch(this.getVoicePitch());
    }

    @Override
    public void bridge$finishDeathEvent(EntityDeathEvent event, DamageSource source) {
        this.arclight$deathEvent = event;
        LivingEntity self = (LivingEntity) (Object) this;
        if (event.isCancelled()) {
            this.arclight$deathChanges.clear();
            this.dead = false;
            if (!(self instanceof ServerPlayer) || self.getHealth() <= 0) self.setHealth((float) event.getReviveHealth());
            ((io.izzel.arclight.common.bridge.core.world.entity.LivingEntityBridge) self).bridge$setExpToDrop(0);
            return;
        }
        if (event.shouldPlayDeathSound() && event.getDeathSound() != null && event.getDeathSoundCategory() != null) {
            self.level().playSound(self instanceof net.minecraft.world.entity.player.Player player ? player : null,
                self.getX(), self.getY(), self.getZ(), CraftSound.bukkitToMinecraft(event.getDeathSound()),
                net.minecraft.sounds.SoundSource.valueOf(event.getDeathSoundCategory().name()), event.getDeathSoundVolume(), event.getDeathSoundPitch());
            this.arclight$playSecondaryHurtSound(source);
        }
        if (this.arclight$deathLootMoved) {
            LivingEntity killer = self.getKillCredit();
            if (killer != null) killer.awardKillScore(self, source);
        }
        var changes = List.copyOf(this.arclight$deathChanges);
        this.arclight$deathChanges.clear();
        changes.forEach(Runnable::run);
    }

    @Inject(method = "hurtServer", at = @At("HEAD"))
    private void arclight$beginSound(ServerLevel level, DamageSource source, float damage,
            org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
        this.arclight$fullDeathSound = false;
    }

    @WrapOperation(method = "hurtServer", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;makeSound(Lnet/minecraft/sounds/SoundEvent;)V"))
    private void arclight$delayDeathSound(LivingEntity entity, SoundEvent sound, Operation<Void> original) {
        this.arclight$fullDeathSound = true;
    }

    @WrapOperation(method = "hurtServer", at = @At(value = "INVOKE", ordinal = 0,
        target = "Lnet/minecraft/world/entity/LivingEntity;playSecondaryHurtSound(Lnet/minecraft/world/damagesource/DamageSource;)V"))
    private void arclight$delaySecondary(LivingEntity entity, DamageSource source, Operation<Void> original) {}

    @Decorate(method = "hurtServer", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;die(Lnet/minecraft/world/damagesource/DamageSource;)V"))
    private void arclight$deathSoundScope(LivingEntity entity, DamageSource source) throws Throwable {
        this.silentDeath = !this.arclight$fullDeathSound;
        try {
            DecorationOps.callsite().invoke(entity, source);
        } finally {
            this.silentDeath = false;
        }
    }

    @Decorate(method = "die", inject = true, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getKillCredit()Lnet/minecraft/world/entity/LivingEntity;"))
    private void arclight$deathBeforeEffects(DamageSource source) throws Throwable {
        LivingEntity self = (LivingEntity) (Object) this;
        if (!(self.level() instanceof ServerLevel level)) return;
        this.bridge$resetDeathEvent();
        this.dead = true;
        this.arclight$deathLootMoved = true;
        try {
            this.dropAllDeathLoot(level, source);
        } finally {
            this.arclight$skulls = null;
            this.arclight$skullSource = null;
        }
        if (this.bridge$deathCancelled()) {
            this.arclight$deathLootMoved = false;
            DecorationOps.cancel().invoke();
            return;
        }
    }

    @Decorate(method = "die", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;dropAllDeathLoot(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;)V"))
    private void arclight$alreadyDropped(LivingEntity entity, ServerLevel level, DamageSource source) throws Throwable {
        if (!this.arclight$deathLootMoved) DecorationOps.callsite().invoke(entity, level, source);
    }

    @Decorate(method = "die", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;awardKillScore(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/damagesource/DamageSource;)V"))
    private void arclight$alreadyAwarded(LivingEntity killer, Entity victim, DamageSource source) throws Throwable {
        if (!this.arclight$deathLootMoved) DecorationOps.callsite().invoke(killer, victim, source);
    }

    @WrapOperation(method = "die", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;stopUsingItem()V"))
    private void arclight$paperStopUsing(LivingEntity entity, Operation<Void> original) {}

    @Inject(method = "die", at = @At("RETURN"))
    private void arclight$endDeath(DamageSource source, CallbackInfo ci) {
        this.arclight$deathLootMoved = false;
    }

    @Inject(method = "dropAllDeathLoot", at = @At("HEAD"))
    private void arclight$beginLoot(ServerLevel level, DamageSource source, CallbackInfo ci) {
        this.arclight$deathEvent = null;
    }
}
