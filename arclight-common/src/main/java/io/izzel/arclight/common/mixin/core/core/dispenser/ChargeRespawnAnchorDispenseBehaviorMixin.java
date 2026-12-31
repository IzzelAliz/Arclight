package io.izzel.arclight.common.mixin.core.core.dispenser;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.ChargeRespawnAnchorDispenseBehavior;
import net.minecraft.core.dispenser.DispenseBehavior.DispenseResult;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.world.item.ItemStack;
import org.bukkit.craftbukkit.event.CraftEventFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChargeRespawnAnchorDispenseBehavior.class)
public abstract class ChargeRespawnAnchorDispenseBehaviorMixin {

    @Inject(method = "execute", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/RespawnAnchorBlock;charge(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)V"),
        cancellable = true, require = 1, allow = 1)
    private void arclight$dispense(BlockSource source, ItemStack dispensed, CallbackInfoReturnable<DispenseResult> cir,
                                   @Local(ordinal = 0) BlockPos target) {
        DispenseResult result = CraftEventFactory.handleBlockDispenseEvent(source, target, dispensed, (DispenseBehavior) (Object) this);
        if (result != null) {
            cir.setReturnValue(result);
        }
    }
}
