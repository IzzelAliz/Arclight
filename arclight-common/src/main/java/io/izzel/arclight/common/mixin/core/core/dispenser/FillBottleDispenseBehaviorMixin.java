package io.izzel.arclight.common.mixin.core.core.dispenser;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.dispenser.DispenseBehavior.DispenseResult;
import net.minecraft.core.dispenser.FillBottleDispenseBehavior;
import net.minecraft.world.item.ItemStack;
import org.bukkit.craftbukkit.event.CraftEventFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FillBottleDispenseBehavior.class)
public abstract class FillBottleDispenseBehaviorMixin {

    @Inject(method = "execute", at = {
        @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;getBlock()Lnet/minecraft/world/level/block/Block;"),
        @At(value = "INVOKE", target = "Lnet/minecraft/world/item/alchemy/PotionContents;createItemStack(Lnet/minecraft/world/item/Item;Lnet/minecraft/core/Holder;)Lnet/minecraft/world/item/ItemStack;")
    }, cancellable = true, require = 2, expect = 2, allow = 2)
    private void arclight$dispense(BlockSource source, ItemStack dispensed, CallbackInfoReturnable<DispenseResult> cir,
                                   @Local(ordinal = 0) BlockPos target) {
        DispenseResult result = CraftEventFactory.handleBlockDispenseEvent(source, target, dispensed, (DispenseBehavior) (Object) this);
        if (result != null) {
            cir.setReturnValue(result);
        }
    }
}
