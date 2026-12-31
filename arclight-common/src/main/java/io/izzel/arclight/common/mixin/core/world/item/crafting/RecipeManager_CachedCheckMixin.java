package io.izzel.arclight.common.mixin.core.world.item.crafting;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.world.item.crafting.RecipeManager$1")
public abstract class RecipeManager_CachedCheckMixin {

    @Unique private RecipeInput arclight$lastInput;

    @ModifyExpressionValue(method = "getRecipeFor", require = 1, allow = 1,
        at = @At(value = "FIELD", opcode = org.objectweb.asm.Opcodes.GETFIELD,
            target = "Lnet/minecraft/world/item/crafting/RecipeManager$1;lastRecipe:Lnet/minecraft/resources/ResourceKey;"))
    private ResourceKey<Recipe<?>> arclight$checkInput(ResourceKey<Recipe<?>> key, @Local(argsOnly = true) RecipeInput input) {
        RecipeInput previous = this.arclight$lastInput;
        if (previous == null || previous.size() != input.size()) return null;
        for (int slot = 0; slot < previous.size(); slot++) {
            if (!ItemStack.isSameItemSameComponents(previous.getItem(slot), input.getItem(slot))) return null;
        }
        return key;
    }

    @Inject(method = "getRecipeFor", require = 1, allow = 1,
        at = @At(value = "FIELD", opcode = org.objectweb.asm.Opcodes.PUTFIELD, shift = At.Shift.AFTER,
            target = "Lnet/minecraft/world/item/crafting/RecipeManager$1;lastRecipe:Lnet/minecraft/resources/ResourceKey;"))
    private void arclight$rememberInput(CallbackInfoReturnable<?> cir, @Local(argsOnly = true) RecipeInput input) {
        this.arclight$lastInput = input;
    }
}
