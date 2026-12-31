package io.izzel.arclight.common.bridge.core.world.item.crafting;

import com.google.common.collect.Multimap;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeMap;
import net.minecraft.world.item.crafting.RecipeType;

import java.util.Map;

public interface RecipeManagerBridge {

    void bridge$addRecipe(RecipeHolder<?> recipe);

    void bridge$clearRecipes();

    void bridge$addRecipeWithoutRefresh(RecipeHolder<?> recipe);

    boolean bridge$removeRecipeWithoutRefresh(net.minecraft.resources.ResourceKey<net.minecraft.world.item.crafting.Recipe<?>> key);

    void bridge$finalizeRecipeChanges();

    void bridge$resetBrewingRecipes(net.minecraft.core.RegistryAccess registryAccess);

    boolean removeRecipe(net.minecraft.resources.ResourceKey<net.minecraft.world.item.crafting.Recipe<?>> key);

    default RecipeMap bridge$platform$createRecipeMap(Multimap<RecipeType<?>, RecipeHolder<?>> byType, Map<ResourceKey<Recipe<?>>, RecipeHolder<?>> byKey) {
        return new RecipeMap(byType, byKey);
    }

    default void bridge$syncModRecipeContent(net.minecraft.server.level.ServerPlayer player) {
    }

    default void addRecipe(net.minecraft.world.item.crafting.RecipeHolder<?> recipe) {
        this.bridge$addRecipe(recipe);
    }

    default void clearRecipes() {
        this.bridge$clearRecipes();
    }

}
