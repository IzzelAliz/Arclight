package io.izzel.arclight.common.mixin.core.world.entity.animal;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.izzel.arclight.common.mod.server.block.DispenserBlockHooks;
import net.minecraft.world.entity.animal.cow.MushroomCow;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

// Defaults were split before the event. Preserve each edited stack through the native drop loop.
@Mixin({Sheep.class, MushroomCow.class})
public abstract class ShearStackMixin {

    @ModifyExpressionValue(method = {
        "lambda$shear$0(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;)V",
        "lambda$shear$1(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;)V",
        "lambda$shear$2(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;)V",
        "lambda$shear$2(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;)V"
    },
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getCount()I"), require = 1, allow = 1)
    private int arclight$dropCount(int count, @Local(argsOnly = true) ItemStack stack) {
        var shear = DispenserBlockHooks.shear;
        return shear != null && shear.isSelected(this, stack) ? 1 : count;
    }

    @ModifyArg(method = {
        "lambda$shear$0(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;)V",
        "lambda$shear$1(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;)V",
        "lambda$shear$2(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;)V",
        "lambda$shear$2(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;)V"
    },
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;copyWithCount(I)Lnet/minecraft/world/item/ItemStack;"), index = 0, require = 1, allow = 1)
    private int arclight$stackSize(int count, @Local(argsOnly = true) ItemStack stack) {
        var shear = DispenserBlockHooks.shear;
        return shear != null && shear.isSelected(this, stack) ? stack.getCount() : count;
    }
}
