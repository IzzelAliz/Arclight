package io.izzel.arclight.common.mixin.bukkit;

import net.minecraft.world.item.crafting.RecipeHolder;
import org.bukkit.craftbukkit.inventory.CraftTransmuteRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = CraftTransmuteRecipe.class, remap = false)
public abstract class CraftTransmuteRecipeMixin {

    @Inject(method = "toMinecraftRecipe", at = @At("HEAD"))
    private void arclight$validateMaterialCount(CallbackInfoReturnable<RecipeHolder<?>> cir) {
        CraftTransmuteRecipe recipe = (CraftTransmuteRecipe) (Object) this;
        arclight$validateBounds(recipe.getMinimumMaterialCount(), recipe.getMaximumMaterialCount());
    }

    private static void arclight$validateBounds(int min, int max) {
        if (min < 1 || max > 8 || min > max) {
            throw new IllegalArgumentException("Transmute material count must satisfy 1 <= minimum <= maximum <= 8");
        }
    }
}
