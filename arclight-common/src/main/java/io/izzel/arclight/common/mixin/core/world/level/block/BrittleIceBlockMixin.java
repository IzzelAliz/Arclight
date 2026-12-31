package io.izzel.arclight.common.mixin.core.world.level.block;

import io.izzel.arclight.mixin.Decorate;
import io.izzel.arclight.mixin.DecorationOps;
import io.izzel.arclight.mixin.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BrittleIceBlock;
import net.minecraft.world.level.block.CrackingIceBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.bukkit.craftbukkit.event.CraftEventFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BrittleIceBlock.class)
public abstract class BrittleIceBlockMixin {

    @Decorate(method = "stepOn", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/BrittleIceBlock;slightlyMelt(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)Z"), require = 1, allow = 1)
    private boolean arclight$stepCrack(BrittleIceBlock block, BlockState state, Level level, BlockPos pos,
                                        @Local(ordinal = 0) Entity entity) throws Throwable {
        int age = state.getValue(CrackingIceBlock.AGE);
        if (age < 3 && !CraftEventFactory.callEntityChangeBlockEvent(entity, pos, state.setValue(CrackingIceBlock.AGE, age + 1))) {
            // Skip only this crack. The caller still schedules the next tick.
            return false;
        }
        return (boolean) DecorationOps.callsite().invoke(block, state, level, pos);
    }

    @Inject(method = "melt", at = @At("HEAD"), cancellable = true)
    private void arclight$fadeBeforeBreaking(BlockState state, Level level, BlockPos pos, CallbackInfo ci) {
        if (CraftEventFactory.callBlockFadeEvent(level, pos, ((BrittleIceBlock) (Object) this).meltsInto()).isCancelled()) {
            ci.cancel();
        }
    }
}
