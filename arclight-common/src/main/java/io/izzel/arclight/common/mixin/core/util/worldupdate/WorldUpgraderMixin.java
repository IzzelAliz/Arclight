package io.izzel.arclight.common.mixin.core.util.worldupdate;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.izzel.arclight.common.bridge.core.world.level.storage.LevelStorageSourceBridge.LevelStorageAccessBridge;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.util.worldupdate.WorldUpgrader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.stream.Stream;

@Mixin(WorldUpgrader.class)
public abstract class WorldUpgraderMixin {

    @ModifyExpressionValue(
        method = "<init>",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/core/HolderLookup;listElementIds()Ljava/util/stream/Stream;"),
        require = 1, expect = 1, allow = 1
    )
    private Stream<ResourceKey<LevelStem>> arclight$restrictTypedDimensionEnumeration(
        Stream<ResourceKey<LevelStem>> registryDimensions,
        @Local(argsOnly = true) LevelStorageSource.LevelStorageAccess levelSource
    ) {
        final ResourceKey<LevelStem> typeKey = ((LevelStorageAccessBridge) (Object) levelSource).bridge$getTypeKey();
        return typeKey == null ? registryDimensions : Stream.of(typeKey);
    }
}
