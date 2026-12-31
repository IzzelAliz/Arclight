package io.izzel.arclight.common.mixin.core.core.dispenser;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Cancellable;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import io.izzel.arclight.common.mod.server.block.DispenserBlockHooks;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior.DispenseResult;
import net.minecraft.core.dispenser.PlaceArmorStandDispenseBehavior;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PostSpawnProcessor;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.bukkit.util.Vector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlaceArmorStandDispenseBehavior.class)
public abstract class PlaceArmorStandDispenseBehaviorMixin {

    @WrapOperation(method = "execute", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/EntityType;appendDefaultStackConfig(Lnet/minecraft/world/entity/PostSpawnProcessor;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/entity/PostSpawnProcessor;"), require = 1, allow = 1)
    private PostSpawnProcessor<ArmorStand> arclight$configure(PostSpawnProcessor<ArmorStand> processor, Level level,
            ItemStack stack, LivingEntity owner, Operation<PostSpawnProcessor<ArmorStand>> original, BlockSource source,
            @Share("shrink") LocalBooleanRef shrink, @Cancellable CallbackInfoReturnable<DispenseResult> cir) {
        var spawn = DispenserBlockHooks.prepareSpawn(source, stack, new Vector());
        if (spawn.result() != null) {
            cir.setReturnValue(spawn.result());
            return null;
        }
        shrink.set(spawn.shrink());
        return original.call(processor, level, spawn.item(), owner);
    }

    @WrapWithCondition(method = "execute", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;shrink(I)V"), require = 1, allow = 1)
    private boolean arclight$consume(ItemStack stack, int amount, @Share("shrink") LocalBooleanRef shrink) {
        return shrink.get();
    }
}
