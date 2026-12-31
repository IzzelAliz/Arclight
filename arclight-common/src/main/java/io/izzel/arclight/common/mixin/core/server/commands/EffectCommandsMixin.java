package io.izzel.arclight.common.mixin.core.server.commands;

import io.izzel.arclight.common.bridge.core.world.entity.LivingEntityBridge;
import io.izzel.arclight.mixin.Decorate;
import io.izzel.arclight.mixin.DecorationOps;
import net.minecraft.core.Holder;
import net.minecraft.server.commands.EffectCommands;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EffectCommands.class)
public class EffectCommandsMixin {

    @Decorate(method = "addEffects", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/LivingEntity;addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z"), require = 1, allow = 1)
    private static boolean arclight$addReason(LivingEntity target, MobEffectInstance effect, Entity source) throws Throwable {
        LivingEntityBridge bridge = (LivingEntityBridge) target;
        var previous = bridge.bridge$getEffectCause().orElse(null);
        bridge.bridge$pushEffectCause(EntityPotionEffectEvent.Cause.COMMAND);
        try {
            return (boolean) DecorationOps.callsite().invoke(target, effect, source);
        } finally {
            bridge.bridge$pushEffectCause(previous);
        }
    }

    @Decorate(method = "clearEffects", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/LivingEntity;removeAllEffects()Z"), require = 1, allow = 1)
    private static boolean arclight$removeAllReason(LivingEntity target) throws Throwable {
        LivingEntityBridge bridge = (LivingEntityBridge) target;
        var previous = bridge.bridge$getEffectCause().orElse(null);
        bridge.bridge$pushEffectCause(EntityPotionEffectEvent.Cause.COMMAND);
        try {
            return (boolean) DecorationOps.callsite().invoke(target);
        } finally {
            bridge.bridge$pushEffectCause(previous);
        }
    }

    @Decorate(method = "removeEffects", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/LivingEntity;removeEffect(Lnet/minecraft/core/Holder;)Z"), require = 1, allow = 1)
    private static boolean arclight$removeReason(LivingEntity target, Holder<MobEffect> effect) throws Throwable {
        LivingEntityBridge bridge = (LivingEntityBridge) target;
        var previous = bridge.bridge$getEffectCause().orElse(null);
        bridge.bridge$pushEffectCause(EntityPotionEffectEvent.Cause.COMMAND);
        try {
            return (boolean) DecorationOps.callsite().invoke(target, effect);
        } finally {
            bridge.bridge$pushEffectCause(previous);
        }
    }
}
