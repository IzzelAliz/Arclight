package io.izzel.arclight.common.bridge.core.world.level;

import it.unimi.dsi.fastutil.objects.Object2LongOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.dimension.LevelStem;
import org.bukkit.craftbukkit.CraftServer;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.craftbukkit.block.CapturedBlockState;
import org.bukkit.entity.SpawnCategory;
import org.bukkit.generator.ChunkGenerator;

import java.util.List;
import java.util.Map;

public interface WorldBridge extends IWorldWriterBridge, LevelAccessorBridge {

    BlockPos bridge$swapDestroySource(BlockPos source);

    int bridge$getWakeupInactiveAnimals();
    void bridge$setWakeupInactiveAnimals(int value);
    int bridge$getWakeupInactiveFlying();
    void bridge$setWakeupInactiveFlying(int value);
    int bridge$getWakeupInactiveMonsters();
    void bridge$setWakeupInactiveMonsters(int value);
    int bridge$getWakeupInactiveVillagers();
    void bridge$setWakeupInactiveVillagers(int value);


    default CraftWorld getWorld() {
        return bridge$getWorld();
    }

    default CraftServer getCraftServer() {
        return bridge$getServer();
    }

    default BlockEntity getBlockEntity(BlockPos pos, boolean validate) {
        return bridge$getTileEntity(pos, validate);
    }

    CraftServer bridge$getServer();

    CraftWorld bridge$getWorld();

    boolean bridge$isPvpMode();

    boolean bridge$isPopulating();

    void bridge$setPopulating(boolean populating);

    ChunkGenerator bridge$getGenerator();

    BlockEntity bridge$getTileEntity(BlockPos pos, boolean validate);

    io.papermc.paper.configuration.WorldConfiguration bridge$paperConfig();

    Object2LongOpenHashMap<SpawnCategory> bridge$ticksPerSpawnCategory();

    ResourceKey<LevelStem> bridge$getTypeKey();

    void bridge$setLastPhysicsProblem(BlockPos pos);

    boolean bridge$preventPoiUpdated();

    void bridge$preventPoiUpdated(boolean b);

    void bridge$forge$notifyAndUpdatePhysics(BlockPos pos, LevelChunk chunk, BlockState oldBlock, BlockState newBlock, int i, int j);

    default boolean bridge$forge$onBlockPlace(BlockPos pos, LivingEntity livingEntity, Direction direction) {
        return false;
    }

    default boolean bridge$forge$mobGriefing(Entity entity) {
        return this instanceof ServerLevel level && level.getGameRules().get(GameRules.MOB_GRIEFING);
    }

    default void bridge$forge$onPotionBrewed(NonNullList<ItemStack> stacks) {}

    default boolean bridge$forge$restoringBlockSnapshots() {
        return false;
    }

    Map<BlockPos, CapturedBlockState> bridge$getCapturedBlockState();

    Map<BlockPos, BlockEntity> bridge$getCapturedBlockEntity();

    List<ItemEntity> bridge$swapPlacementDrops(List<ItemEntity> drops);

    boolean bridge$capturePlacementDrop(ItemEntity drop);

    void bridge$commitPlacementDrops(List<ItemEntity> drops);

    default void bridge$platform$startCaptureBlockBreak() {}

    default boolean bridge$isCapturingBlockBreak() {
        return false;
    }

    default void bridge$platform$endCaptureBlockBreak() {}

    default io.papermc.paper.configuration.WorldConfiguration paperConfig() {
        return this.bridge$paperConfig();
    }

    default net.minecraft.resources.ResourceKey<net.minecraft.world.level.dimension.LevelStem> getTypeKey() {
        return this.bridge$getTypeKey();
    }

}
