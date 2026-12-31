package io.izzel.arclight.neoforge.mixin.neoforge;

import io.izzel.arclight.common.mod.server.event.ArclightEventFactory;
import io.izzel.arclight.mixin.Decorate;
import io.izzel.arclight.mixin.DecorationOps;
import io.izzel.arclight.mixin.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidInteractionRegistry;
import org.bukkit.craftbukkit.block.CraftBlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = FluidInteractionRegistry.InteractionInformation.class, remap = false)
public abstract class FluidInteractionInformationMixin_NeoForge {

    @Decorate(method = "lambda$new$3(Ljava/util/function/Function;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/material/FluidState;)V", remap = false,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;setBlockAndUpdate(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z", remap = false), require = 1, allow = 1)
    private static boolean arclight$formLavaBlock(Level level, BlockPos pos, BlockState state,
                                                  @Local(ordinal = 0) FluidState currentState) throws Throwable {
        // NeoForge also uses this callback for other registered fluids.
        boolean lava = currentState.getType() == Fluids.LAVA;
        if (lava) {
            var event = ArclightEventFactory.callBlockFormEvent(level, pos, state, Block.UPDATE_ALL, null);
            if (event != null) {
                if (event.isCancelled()) {
                    return (boolean) DecorationOps.cancel().invoke();
                }
                state = ((CraftBlockState) event.getNewState()).getHandle();
            }
        }
        boolean written = (boolean) DecorationOps.callsite().invoke(level, pos, state);
        // The callback discards the setter result and would still play event 1501.
        if (lava && !written) {
            return (boolean) DecorationOps.cancel().invoke();
        }
        return written;
    }
}
