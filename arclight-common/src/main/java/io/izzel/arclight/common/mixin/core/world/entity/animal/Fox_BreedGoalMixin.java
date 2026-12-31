package io.izzel.arclight.common.mixin.core.world.entity.animal;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import io.izzel.arclight.common.bridge.core.server.level.ServerLevelBridge;
import io.izzel.arclight.common.bridge.core.world.entity.animal.AnimalBridge;
import io.izzel.arclight.common.mod.util.FertilizeEggRandom;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.fox.Fox;
import org.bukkit.craftbukkit.event.CraftEventFactory;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.world.entity.animal.fox.Fox$FoxBreedGoal")
public abstract class Fox_BreedGoalMixin extends BreedGoal {

    public Fox_BreedGoalMixin(Animal animal, double speedIn) {
        super(animal, speedIn);
    }

    // Both trust branches join at the loveCause check, after the loader has selected the child.
    @Inject(method = "breed()V", cancellable = true, require = 1, allow = 1,
        slice = @Slice(from = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/animal/fox/Fox;addTrustedEntity(Lnet/minecraft/world/entity/LivingEntity;)V", ordinal = 1)),
        at = @At(value = "JUMP", opcode = Opcodes.IFNULL))
    private void arclight$breed(CallbackInfo ci, @Local Fox offspring, @Local(ordinal = 2) ServerPlayer loveCause,
                                @Share("breedExperience") LocalIntRef experience) {
        offspring.setAge(AgeableMob.BABY_START_AGE);
        offspring.snapTo(this.animal.getX(), this.animal.getY(), this.animal.getZ(), 0.0F, 0.0F);
        int proposed = this.animal.getRandom().nextInt(7) + 1;
        var event = CraftEventFactory.callEntityBreedEvent(offspring, this.animal, this.partner, loveCause,
            ((AnimalBridge) this.animal).bridge$getBreedItem(), proposed);
        if (event.isCancelled()) {
            this.animal.resetLove();
            this.partner.resetLove();
            ci.cancel();
            return;
        }
        experience.set(event.getExperience());
    }

    // The event must see the initialized child; do not overwrite listener changes afterwards.
    @WrapWithCondition(method = "breed()V", require = 1, allow = 1,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/animal/fox/Fox;setAge(I)V"))
    private boolean arclight$skipLateAge(Fox offspring, int age) {
        return false;
    }

    @WrapWithCondition(method = "breed()V", require = 1, allow = 1,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/animal/fox/Fox;snapTo(DDDFF)V"))
    private boolean arclight$skipLatePosition(Fox offspring, double x, double y, double z, float yaw, float pitch) {
        return false;
    }

    @Inject(method = "breed()V", require = 1, allow = 1,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;addFreshEntityWithPassengers(Lnet/minecraft/world/entity/Entity;)V"))
    private void arclight$spawnReason(CallbackInfo ci) {
        ((ServerLevelBridge) this.level).bridge$pushAddEntityReason(CreatureSpawnEvent.SpawnReason.BREEDING);
    }

    @Inject(method = "breed()V", cancellable = true, require = 1, allow = 1,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;getGameRules()Lnet/minecraft/world/level/gamerules/GameRules;"))
    private void arclight$skipExperience(CallbackInfo ci, @Share("breedExperience") LocalIntRef experience) {
        if (experience.get() <= 0) {
            ci.cancel();
        }
    }

    @ModifyExpressionValue(method = "breed()V", require = 1, allow = 1,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/animal/Animal;getRandom()Lnet/minecraft/util/RandomSource;"))
    private RandomSource arclight$breedExperience(RandomSource random, @Share("breedExperience") LocalIntRef experience) {
        return new FertilizeEggRandom(random, experience.get());
    }
}
