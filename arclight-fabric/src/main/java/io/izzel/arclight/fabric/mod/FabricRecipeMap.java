package io.izzel.arclight.fabric.mod;

import com.google.common.collect.Multimap;
import net.fabricmc.fabric.impl.recipe.sync.RecipeSyncImpl;
import net.fabricmc.fabric.impl.recipe.sync.SyncedSerializerAwarePreparedRecipe;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeMap;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

// Fabric indexes only RecipeMap.create, which would recreate the holders and lose Bukkit recipe priority.
// https://github.com/IzzelAliz/Arclight/issues/2202
public final class FabricRecipeMap extends RecipeMap implements SyncedSerializerAwarePreparedRecipe {

    private final Map<RecipeSerializer<?>, List<RecipeHolder<?>>> bySerializer = new IdentityHashMap<>();

    public FabricRecipeMap(Multimap<RecipeType<?>, RecipeHolder<?>> byType, Map<ResourceKey<Recipe<?>>, RecipeHolder<?>> byKey) {
        super(byType, byKey);
        for (var serializer : RecipeSyncImpl.getSyncedSerializers()) {
            this.bySerializer.put(serializer, new ArrayList<>());
        }
        for (var holder : byKey.values()) {
            var recipes = this.bySerializer.get(holder.value().getSerializer());
            if (recipes != null) {
                recipes.add(holder);
            }
        }
    }

    @Override
    public List<RecipeHolder<?>> fabric_getRecipesBySyncedSerializer(RecipeSerializer<?> serializer) {
        return this.bySerializer.get(serializer);
    }
}
