package io.izzel.arclight.fabric.mixin.fabric.recipe;

import net.fabricmc.fabric.impl.recipe.sync.RecipeSyncImpl;
import net.fabricmc.fabric.impl.recipe.sync.SyncedSerializerAwarePreparedRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeMap;
import net.minecraft.world.item.crafting.RecipeSerializer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.List;

@Mixin(value = RecipeSyncImpl.class, remap = false)
public class RecipeSyncImplMixin {

    // Fabric only builds its synced recipe index in RecipeMap.create, but Arclight
    // replaces the RecipeMap through its constructor when plugins change recipes.
    @Redirect(method = "sendRecipes", remap = false, at = @At(value = "INVOKE", remap = false, target = "Lnet/fabricmc/fabric/impl/recipe/sync/SyncedSerializerAwarePreparedRecipe;fabric_getRecipesBySyncedSerializer(Lnet/minecraft/world/item/crafting/RecipeSerializer;)Ljava/util/List;"))
    private static List<RecipeHolder<?>> arclight$readCurrentRecipes(SyncedSerializerAwarePreparedRecipe recipes, RecipeSerializer<?> serializer) {
        if (!RecipeSyncImpl.isSynced(serializer)) {
            return null;
        }
        return ((RecipeMap) recipes).values().stream().filter(recipe -> recipe.value().getSerializer() == serializer).toList();
    }
}
