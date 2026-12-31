package io.izzel.arclight.common.mixin.core.world.level.block;

import io.izzel.arclight.mixin.Decorate;
import io.izzel.arclight.mixin.DecorationOps;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CrackingIceBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.bukkit.craftbukkit.event.CraftEventFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(CrackingIceBlock.class)
public abstract class CrackingIceBlockMixin {

    @Decorate(method = "slightlyMelt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z"), require = 1, allow = 1)
    private boolean arclight$fadeBeforeCracking(Level level, BlockPos pos, BlockState next, int flags) throws Throwable {
        if (CraftEventFactory.callBlockFadeEvent(level, pos, next).isCancelled()) {
            // The native setter result is discarded; veto the sound, particles and game event too.
            return (boolean) DecorationOps.cancel().invoke(false);
        }
        return (boolean) DecorationOps.callsite().invoke(level, pos, next, flags);
    }
}
