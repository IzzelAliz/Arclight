package io.izzel.arclight.common.mixin.core.world.level.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.TraversalNodeStatus;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.bukkit.craftbukkit.block.CraftBlock;
import org.bukkit.craftbukkit.block.CraftBlockState;
import org.bukkit.craftbukkit.util.BlockStateListPopulator;
import org.bukkit.event.block.SpongeAbsorbEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

import java.util.List;

import static net.minecraft.world.level.block.Block.dropResources;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED;

@Mixin(SpongeBlock.class)
public class SpongeBlockMixin {

    @Shadow @Final private static Direction[] ALL_DIRECTIONS;

    /**
     * @author IzzelAliz
     * @reason
     */
    @SuppressWarnings("unchecked")
    @Overwrite
    private boolean removeWaterBreadthFirstSearch(Level world, BlockPos blockposition) {
        BlockStateListPopulator blockList = new BlockStateListPopulator(world); // CraftBukkit - Use BlockStateListPopulator
        BlockPos.breadthFirstTraversal(blockposition, 6, 65, (blockposition1, consumer) -> {
            Direction[] aenumdirection = ALL_DIRECTIONS;
            int i = aenumdirection.length;

            for (int j = 0; j < i; ++j) {
                Direction enumdirection = aenumdirection[j];

                consumer.accept(blockposition1.relative(enumdirection));
            }

        }, (blockposition1) -> {
            if (blockposition1.equals(blockposition)) {
                return TraversalNodeStatus.ACCEPT;
            } else {
                // CraftBukkit start
                BlockState iblockdata = blockList.getBlockState(blockposition1);
                FluidState fluid = blockList.getFluidState(blockposition1);
                // CraftBukkit end

                if (!fluid.is(FluidTags.WATER)) {
                    return TraversalNodeStatus.SKIP;
                } else {
                    Block block = iblockdata.getBlock();

                    if (block instanceof BucketPickup) {
                        BucketPickup ifluidsource = (BucketPickup) block;

                        if (!ifluidsource.pickupBlock(null, blockList, blockposition1, iblockdata).isEmpty()) { // CraftBukkit
                            return TraversalNodeStatus.ACCEPT;
                        }
                    }

                    if (iblockdata.getBlock() instanceof LiquidBlock) {
                        blockList.setBlock(blockposition1, Blocks.AIR.defaultBlockState(), 3); // CraftBukkit
                    } else {
                        if (!iblockdata.is(Blocks.KELP) && !iblockdata.is(Blocks.KELP_PLANT) && !iblockdata.is(Blocks.SEAGRASS) && !iblockdata.is(Blocks.TALL_SEAGRASS)) {
                            return TraversalNodeStatus.SKIP;
                        }

                        blockList.setBlock(blockposition1, Blocks.AIR.defaultBlockState(), 3);
                        // CraftBukkit end
                    }

                    return TraversalNodeStatus.ACCEPT;
                }
            }
        });
        List<CraftBlockState> blocks = blockList.getSnapshotBlocks();
        if (blocks.isEmpty() || !new SpongeAbsorbEvent(CraftBlock.at(world, blockposition), (List) blocks).callEvent()) {
            return false;
        }
        if (!world.getBlockState(blockposition).is((SpongeBlock) (Object) this)) {
            return false;
        }
        for (CraftBlockState snapshot : blocks) {
            BlockPos pos = snapshot.getPosition();
            BlockState state = world.getBlockState(pos);
            BlockState newState = snapshot.getHandle();
            if (!state.getFluidState().is(FluidTags.WATER)) {
                continue;
            }
            if (state.hasProperty(WATERLOGGED) || newState.hasProperty(WATERLOGGED)) {
                if (newState.is(state.getBlock())) {
                    world.setBlock(pos, state.setValue(WATERLOGGED, newState.getValue(WATERLOGGED)), snapshot.getFlags());
                } else if (state.getBlock() instanceof BucketPickup pickup) {
                    pickup.pickupBlock(null, world, pos, state);
                }
                continue;
            }
            if (newState.isAir() && !(state.getBlock() instanceof BucketPickup)) {
                dropResources(state, world, pos);
            }
            snapshot.place(snapshot.getFlags());
        }
        return world.getBlockState(blockposition).is((SpongeBlock) (Object) this);
    }
}
