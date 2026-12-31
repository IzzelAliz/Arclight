package io.izzel.arclight.common.mixin.core.world.level.material;

import io.izzel.arclight.common.bridge.core.world.level.WorldBridge;
import io.izzel.arclight.common.mod.util.DistValidate;
import io.izzel.arclight.mixin.Decorate;
import io.izzel.arclight.mixin.DecorationOps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FlowingFluid.class)
public abstract class FlowingFluidBlockBreakEventMixin {

    @Decorate(method = "spreadTo(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/Direction;Lnet/minecraft/world/level/material/FluidState;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/LevelAccessor;destroyBlock(Lnet/minecraft/core/BlockPos;Z)Z"), require = 1, allow = 1)
    private boolean arclight$blockBreakSource(LevelAccessor level, BlockPos pos, boolean dropResources,
                                               LevelAccessor hostLevel, BlockPos hostPos, BlockState hostState,
                                               Direction direction, FluidState target) throws Throwable {
        WorldBridge world = level instanceof ServerLevel && DistValidate.isValid(level) ? (WorldBridge) level : null;
        BlockPos previous = world == null ? null : world.bridge$swapDestroySource(pos.relative(direction.getOpposite()));
        try {
            return (boolean) DecorationOps.callsite().invoke(level, pos, dropResources);
        } finally {
            if (world != null) {
                world.bridge$swapDestroySource(previous);
            }
        }
    }
}
