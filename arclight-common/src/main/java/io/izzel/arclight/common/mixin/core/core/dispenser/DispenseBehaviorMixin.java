package io.izzel.arclight.common.mixin.core.core.dispenser;

import com.llamalad7.mixinextras.sugar.Local;
import io.izzel.arclight.common.mod.server.block.DispenserBlockHooks;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.dispenser.DispenseBehavior.DispenseResult;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(DispenseBehavior.class)
public interface DispenseBehaviorMixin {

    @Inject(method = "dispense(Ljava/lang/Iterable;Lnet/minecraft/core/dispenser/BlockSource;Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/ItemStack;",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/core/dispenser/DispenseBehavior$DispenseResult;shouldStop()Z"),
        cancellable = true, require = 1, allow = 1)
    private static void arclight$redispensed(Iterable<DispenseBehavior> behaviors, BlockSource source, ItemStack stack,
            CallbackInfoReturnable<ItemStack> cir, @Local(ordinal = 0) DispenseResult result) {
        if (DispenserBlockHooks.wasRedispensed(result)) {
            cir.setReturnValue(stack);
        }
    }
}
