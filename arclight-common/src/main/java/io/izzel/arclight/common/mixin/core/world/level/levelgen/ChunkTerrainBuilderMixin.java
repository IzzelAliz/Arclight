package io.izzel.arclight.common.mixin.core.world.level.levelgen;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.izzel.arclight.common.bridge.core.world.level.levelgen.ChunkTerrainBuilderBridge;
import io.izzel.arclight.mixin.Decorate;
import io.izzel.arclight.mixin.DecorationOps;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.CarvingMask;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.levelgen.ChunkTerrainBuilder;
import net.minecraft.world.level.levelgen.NoiseChunk;
import net.minecraft.world.level.levelgen.NoiseColumn;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;
import net.minecraft.world.level.levelgen.material.rule.RuleEvaluator;
import org.bukkit.craftbukkit.generator.CustomChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Arrays;

@Mixin(ChunkTerrainBuilder.class)
public abstract class ChunkTerrainBuilderMixin implements ChunkTerrainBuilderBridge {

    @Shadow private static void setBlock(ChunkAccess chunk, int x, int y, int z, BlockState state) { }

    @Unique private static final Holder<Biome> arclight$skipBiome = Holder.direct(null);
    @Unique private ServerLevel arclight$level;
    @Unique private CustomChunkGenerator arclight$generator;
    @Unique private boolean arclight$skipSurface;
    @Unique private boolean arclight$generateNoise;
    @Unique private BlockState arclight$fallback;
    @Unique private ProtoChunk arclight$storage;
    @Unique private NoiseColumn arclight$column;
    @Unique private int[] arclight$heights;

    @Override
    public void bridge$setCustomGenerator(ServerLevel level, CustomChunkGenerator generator) {
        this.arclight$level = level;
        this.arclight$generator = generator;
    }

    @Inject(method = "fillChunk", at = @At("HEAD"), require = 1, allow = 1)
    private void arclight$terrainFlags(ChunkAccess chunk, NoiseChunk noise, CarvingMask mask, CallbackInfo ci) {
        if (this.arclight$generator != null) {
            this.arclight$skipSurface = !this.arclight$generator.shouldGenerateSurface(chunk);
            this.arclight$generateNoise = this.arclight$generator.shouldGenerateNoise(chunk);
            this.arclight$fallback = this.arclight$generator.getLegacyDefaultNoiseBlockState();
        }
    }

    // Both loop boundaries are inside the native try/finally that releases the sections.
    @ModifyExpressionValue(method = "fillChunk", require = 1, allow = 1,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/densityfunction/DensityVolume;sizeX()I"))
    private int arclight$terrainPass(int width, @Local(index = 5) int x,
            @Local(argsOnly = true) ChunkAccess chunk, @Local(argsOnly = true) NoiseChunk noise) {
        if (this.arclight$generator != null) {
            if (x == 0) this.arclight$prepareNoise(chunk, noise, noise.volume());
            if (x == width) {
                this.arclight$generator.buildSurface(chunk);
                this.arclight$generator.applyCarvers(chunk);
            }
        }
        return width;
    }

    @Unique
    private void arclight$prepareNoise(ChunkAccess chunk, NoiseChunk noise, DensityVolume volume) {
        ProtoChunk storage = new ProtoChunk(chunk.getPos(), UpgradeData.EMPTY, this.arclight$level,
            this.arclight$level.palettedContainerFactory(), null);
        this.arclight$storage = storage;
        if (this.arclight$generateNoise) {
            for (int x = 0; x < volume.sizeX(); x++) {
                int localX = SectionPos.sectionRelative(volume.blockX(x));
                for (int z = 0; z < volume.sizeZ(); z++) {
                    int localZ = SectionPos.sectionRelative(volume.blockZ(z));
                    NoiseColumn column = noise.prepareColumn(x, z);
                    for (int y = column.topIndexY(); y >= 0; y--) {
                        BlockState state = column.getBlockForIndex(y);
                        setBlock(storage, localX, column.blockY(y), localZ, state == NoiseColumn.SOLID ? this.arclight$fallback : state);
                    }
                }
            }
        }
        this.arclight$generator.fillFromNoise(storage, chunk);
        var height = chunk.getHeightAccessorForGeneration();
        this.arclight$column = new NoiseColumn(height.getMinY(), height.getHeight());
        this.arclight$heights = new int[volume.sizeX() * volume.sizeZ()];
        for (int x = 0; x < volume.sizeX(); x++) {
            for (int z = 0; z < volume.sizeZ(); z++) {
                this.arclight$heights[x * volume.sizeZ() + z] = this.arclight$readColumn(noise, x, z, height.getMaxY(), null);
            }
        }
    }

    @Unique
    private int arclight$readColumn(NoiseChunk noise, int x, int z, int maxY, NoiseColumn column) {
        int localX = SectionPos.sectionRelative(noise.volume().blockX(x));
        int localZ = SectionPos.sectionRelative(noise.volume().blockZ(z));
        int first = this.arclight$storage.getSectionIndex(this.arclight$column.minBlockY());
        for (int sectionIndex = this.arclight$storage.getSectionIndex(maxY); sectionIndex >= first; sectionIndex--) {
            var section = this.arclight$storage.getSection(sectionIndex);
            if (section.hasOnlyAir()) continue;
            for (int localY = 15; localY >= 0; localY--) {
                BlockState state = section.getBlockState(localX, localY, localZ);
                if (state == NoiseColumn.AIR) continue;
                int y = ((sectionIndex - first) << 4) + localY;
                if (column == null) return y;
                if (state.liquid()) {
                    column.blocks[y] = state;
                    if (noise.aquifer().shouldScheduleFluidUpdate()) column.fluidUpdates.set(y);
                } else {
                    column.blocks[y] = NoiseColumn.SOLID;
                }
            }
        }
        return -1;
    }

    @Decorate(method = "fillChunk", require = 1, allow = 1,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/NoiseChunk;prepareColumn(II)Lnet/minecraft/world/level/levelgen/NoiseColumn;"))
    private NoiseColumn arclight$prepareColumn(NoiseChunk noise, int x, int z) throws Throwable {
        if (this.arclight$generator == null) {
            return (NoiseColumn) DecorationOps.callsite().invoke(noise, x, z);
        }
        int sizeX = noise.volume().sizeX();
        int sizeZ = noise.volume().sizeZ();
        int[] heights = this.arclight$heights;
        NoiseColumn column = this.arclight$column;
        Arrays.fill(column.blocks, NoiseColumn.AIR);
        column.fluidUpdates.clear();
        column.topIndexY = heights[x * sizeZ + z];
        column.surfaceGradientX = heights[Math.min(x + 1, sizeX - 1) * sizeZ + z] - heights[Math.max(x - 1, 0) * sizeZ + z];
        column.surfaceGradientZ = heights[x * sizeZ + Math.min(z + 1, sizeZ - 1)] - heights[x * sizeZ + Math.max(z - 1, 0)];
        if (column.topIndexY >= 0) this.arclight$readColumn(noise, x, z, column.topBlockY(), column);
        return column;
    }

    @Decorate(method = "fillChunk", require = 1, allow = 1,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/ChunkAccess;getBiome(III)Lnet/minecraft/core/Holder;"))
    private Holder<Biome> arclight$surfaceBiome(ChunkAccess chunk, int x, int y, int z) throws Throwable {
        if (this.arclight$skipSurface) return arclight$skipBiome;
        return (Holder<Biome>) DecorationOps.callsite().invoke(chunk, x, y, z);
    }

    @Decorate(method = "fillColumn", require = 1, allow = 1,
        at = @At(value = "INVOKE", ordinal = 0, target = "Lnet/minecraft/world/level/levelgen/material/rule/RuleEvaluator;tryApply(III)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState arclight$surfaceRule(RuleEvaluator rule, int x, int y, int z) throws Throwable {
        if (this.arclight$skipSurface) return this.arclight$fallback;
        return (BlockState) DecorationOps.callsite().invoke(rule, x, y, z);
    }
}
