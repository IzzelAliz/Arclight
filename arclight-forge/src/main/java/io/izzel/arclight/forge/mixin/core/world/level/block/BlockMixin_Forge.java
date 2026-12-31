package io.izzel.arclight.forge.mixin.core.world.level.block;

import io.izzel.arclight.common.bridge.core.world.level.block.BlockBridge;
import io.izzel.arclight.common.bridge.core.world.level.block.BlockDestructionBridge;
import io.izzel.arclight.common.mod.server.event.ArclightEventFactory.BlockDestruction;
import io.izzel.arclight.mixin.Decorate;
import io.izzel.arclight.mixin.DecorationOps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.extensions.IForgeBlock;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Block.class)
public abstract class BlockMixin_Forge implements BlockBridge, BlockDestructionBridge, IForgeBlock {

    @Override
    public int bridge$getDestructionExperience(BlockState state, ServerLevel level, BlockPos pos, Entity breaker) {
        return state.getExpDrop(level, level.getRandom(), pos, 0, 0);
    }

    // Forge delegates the six-argument entry to the overload with a dropXp flag.
    @Decorate(method = "dropResources(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;Z)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;spawnAfterBreak(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/item/ItemStack;ZLnet/minecraft/world/entity/Entity;)V"), require = 1, expect = 1, allow = 1)
    private static void arclight$editedDestructionExperience(BlockState state, ServerLevel level, BlockPos pos,
                                                           ItemStack tool, boolean dropExperience, Entity breaker) throws Throwable {
        BlockDestruction context = BlockDestruction.current(level, pos);
        boolean selectedExperience = context == null && dropExperience;
        DecorationOps.callsite().invoke(state, level, pos, tool, selectedExperience, breaker);
        if (context != null) {
            state.getBlock().popExperience(level, pos, context.experience());
        }
    }

    @Override
    public boolean bridge$forge$onCropsGrowPre(Level level, BlockPos pos, BlockState state, boolean def) {
        return ForgeHooks.onCropsGrowPre(level, pos, state, def);
    }

    @Override
    public void bridge$forge$onCropsGrowPost(Level level, BlockPos pos, BlockState state) {
        ForgeHooks.onCropsGrowPost(level, pos, state);
    }

    @Override
    public void bridge$forge$onCaughtFire(BlockState state, Level level, BlockPos pos, @Nullable Direction direction, @Nullable LivingEntity igniter) {
        this.onCaughtFire(state, level, pos, direction, igniter);
    }

}
