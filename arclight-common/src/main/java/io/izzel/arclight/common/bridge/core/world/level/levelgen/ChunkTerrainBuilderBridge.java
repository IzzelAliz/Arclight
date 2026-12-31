package io.izzel.arclight.common.bridge.core.world.level.levelgen;

import net.minecraft.server.level.ServerLevel;
import org.bukkit.craftbukkit.generator.CustomChunkGenerator;

public interface ChunkTerrainBuilderBridge {

    void bridge$setCustomGenerator(ServerLevel level, CustomChunkGenerator generator);
}
