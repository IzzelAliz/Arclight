package io.izzel.arclight.common.mixin.core.world.level.block;

import io.izzel.arclight.common.mod.util.DistValidate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PathBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.bukkit.craftbukkit.event.CraftEventFactory;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PathBlock.class)
public abstract class DirtPathBlockMixin {

    @Shadow @Final private Block baseBlock;

    @Inject(method = "turnToBaseBlock(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)V",
        at = @At("HEAD"), cancellable = true, require = 1, allow = 1)
    private void arclight$blockFade(Entity source, BlockState state, Level level, BlockPos pos, CallbackInfo ci) {
        if (source == null && DistValidate.isValid(level)
            && CraftEventFactory.callBlockFadeEvent(level, pos, this.baseBlock.defaultBlockState()).isCancelled()) {
            ci.cancel();
        }
    }
}
