package io.izzel.arclight.common.mixin.core.world.level.levelgen;

import io.izzel.arclight.common.bridge.core.world.level.LevelAccessorBridge;
import io.izzel.arclight.common.bridge.core.world.level.levelgen.ChunkTerrainBuilderBridge;
import io.izzel.arclight.common.bridge.core.world.level.levelgen.MaterialRuleContextBridge;
import io.izzel.arclight.common.bridge.core.world.level.levelgen.NoiseBasedChunkGeneratorBridge;
import io.izzel.arclight.mixin.Decorate;
import io.izzel.arclight.mixin.DecorationOps;
import io.izzel.arclight.mixin.Local;
import net.minecraft.core.Holder;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.Util;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeResolver;
import net.minecraft.world.level.biome.NoiseBiomeResolver;
import net.minecraft.world.level.chunk.CarvingMask;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.ChunkTerrainBuilder;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.densityfunction.DensitySamplerSet;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;
import net.minecraft.world.level.levelgen.material.rule.MaterialRule;
import org.bukkit.craftbukkit.generator.CustomChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

@Mixin(NoiseBasedChunkGenerator.class)
public abstract class NoiseBasedChunkGeneratorMixin implements NoiseBasedChunkGeneratorBridge {

    @Unique
    private final ThreadLocal<CustomChunkGenerator> arclight$customGenerator = new ThreadLocal<>();

    @Override
    public CompletableFuture<ChunkAccess> bridge$buildTerrain(ChunkAccess chunk, Blender blender, RandomState randomState,
            StructureManager structureManager, WorldGenRegion carverBiomeRegion,
            Set<Holder<Biome>> possibleBiomes, CustomChunkGenerator customGenerator) {
        CustomChunkGenerator previous = this.arclight$customGenerator.get();
        this.arclight$customGenerator.set(customGenerator);
        try {
            return ((NoiseBasedChunkGenerator) (Object) this).buildTerrain(chunk, blender, randomState,
                structureManager, carverBiomeRegion, possibleBiomes);
        } finally {
            this.arclight$restoreGenerator(previous);
        }
    }

    @Unique
    private void arclight$restoreGenerator(CustomChunkGenerator previous) {
        if (previous == null) {
            this.arclight$customGenerator.remove();
        } else {
            this.arclight$customGenerator.set(previous);
        }
    }

    @Decorate(method = "buildTerrain(Lnet/minecraft/world/level/chunk/ChunkAccess;Lnet/minecraft/world/level/levelgen/blending/Blender;Lnet/minecraft/world/level/levelgen/RandomState;Lnet/minecraft/world/level/StructureManager;Lnet/minecraft/server/level/WorldGenRegion;Ljava/util/Set;)Ljava/util/concurrent/CompletableFuture;", at = @At(value = "INVOKE", target = "Ljava/util/concurrent/CompletableFuture;completedFuture(Ljava/lang/Object;)Ljava/util/concurrent/CompletableFuture;"), require = 1, allow = 1)
    private CompletableFuture<ChunkAccess> arclight$emptyTerrain(Object value) throws Throwable {
        CompletableFuture<ChunkAccess> original = (CompletableFuture<ChunkAccess>) DecorationOps.callsite().invoke(value);
        CustomChunkGenerator generator = this.arclight$customGenerator.get();
        if (generator == null) {
            return original;
        }
        return original.thenApplyAsync(chunk -> {
            generator.fillFromNoise(chunk);
            generator.buildSurface(chunk);
            generator.applyCarvers(chunk);
            return chunk;
        }, Util.backgroundExecutor());
    }

    @ModifyArg(method = "buildTerrain(Lnet/minecraft/world/level/chunk/ChunkAccess;Lnet/minecraft/world/level/levelgen/blending/Blender;Lnet/minecraft/world/level/levelgen/RandomState;Lnet/minecraft/world/level/StructureManager;Lnet/minecraft/server/level/WorldGenRegion;Ljava/util/Set;)Ljava/util/concurrent/CompletableFuture;", index = 0, require = 1, allow = 1,
        at = @At(value = "INVOKE", target = "Ljava/util/concurrent/CompletableFuture;supplyAsync(Ljava/util/function/Supplier;Ljava/util/concurrent/Executor;)Ljava/util/concurrent/CompletableFuture;"))
    private Supplier<ChunkAccess> arclight$terrainTask(Supplier<ChunkAccess> task) {
        CustomChunkGenerator generator = this.arclight$customGenerator.get();
        if (generator == null) return task;
        return () -> {
            CustomChunkGenerator previous = this.arclight$customGenerator.get();
            this.arclight$customGenerator.set(generator);
            try {
                return task.get();
            } finally {
                this.arclight$restoreGenerator(previous);
            }
        };
    }

    @Decorate(method = "buildTerrain(Lnet/minecraft/world/level/chunk/ChunkAccess;Lnet/minecraft/world/level/levelgen/blending/Blender;Lnet/minecraft/world/level/levelgen/RandomState;Lnet/minecraft/world/level/StructureManager;Lnet/minecraft/server/level/WorldGenRegion;Ljava/util/Set;Lnet/minecraft/world/level/levelgen/NoiseSettings;)Lnet/minecraft/world/level/chunk/ChunkAccess;", require = 1, allow = 1,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/NoiseBasedChunkGenerator;generateCarvingMask(Lnet/minecraft/world/level/chunk/ChunkAccess;Lnet/minecraft/world/level/levelgen/blending/Blender;Lnet/minecraft/world/level/levelgen/RandomState;Lnet/minecraft/server/level/WorldGenRegion;Lnet/minecraft/world/level/biome/NoiseBiomeResolver;Lnet/minecraft/world/level/LevelHeightAccessor;Lnet/minecraft/world/level/levelgen/VerticalAnchor$Context;)Lnet/minecraft/world/level/chunk/CarvingMask;"))
    private CarvingMask arclight$carvingMask(NoiseBasedChunkGenerator owner, ChunkAccess chunk, Blender blender,
            RandomState random, WorldGenRegion region, NoiseBiomeResolver biomes, LevelHeightAccessor height,
            VerticalAnchor.Context anchors) throws Throwable {
        CustomChunkGenerator generator = this.arclight$customGenerator.get();
        if (generator != null && !generator.shouldGenerateCaves(chunk)) return null;
        return (CarvingMask) DecorationOps.callsite().invoke(owner, chunk, blender, random, region, biomes, height, anchors);
    }

    @Decorate(method = "buildTerrain(Lnet/minecraft/world/level/chunk/ChunkAccess;Lnet/minecraft/world/level/levelgen/blending/Blender;Lnet/minecraft/world/level/levelgen/RandomState;Lnet/minecraft/world/level/StructureManager;Lnet/minecraft/server/level/WorldGenRegion;Ljava/util/Set;Lnet/minecraft/world/level/levelgen/NoiseSettings;)Lnet/minecraft/world/level/chunk/ChunkAccess;",
        at = @At(value = "NEW", target = "(Lnet/minecraft/world/level/levelgen/RandomState;Lnet/minecraft/world/level/levelgen/densityfunction/DensitySamplerSet;Lnet/minecraft/world/level/levelgen/densityfunction/DensityVolume;Lnet/minecraft/world/level/levelgen/material/rule/MaterialRule;Lnet/minecraft/world/level/biome/BiomeResolver;Ljava/util/Set;)Lnet/minecraft/world/level/levelgen/ChunkTerrainBuilder;"), require = 1, allow = 1)
    private ChunkTerrainBuilder arclight$terrainContext(RandomState random, DensitySamplerSet samplers,
            DensityVolume volume, MaterialRule rule, BiomeResolver biomes, Set<Holder<Biome>> possibleBiomes,
            @Local(ordinal = 0) StructureManager structureManager) throws Throwable {
        var level = ((LevelAccessorBridge) structureManager.level).bridge$getMinecraftWorld();
        MaterialRule boundRule = new MaterialRuleContextBridge.LevelBoundRule(rule, level);
        var builder = (ChunkTerrainBuilder) DecorationOps.callsite().invoke(random, samplers, volume, boundRule, biomes, possibleBiomes);
        CustomChunkGenerator generator = this.arclight$customGenerator.get();
        if (generator != null) {
            ((ChunkTerrainBuilderBridge) builder).bridge$setCustomGenerator(level, generator);
        }
        return builder;
    }
}
