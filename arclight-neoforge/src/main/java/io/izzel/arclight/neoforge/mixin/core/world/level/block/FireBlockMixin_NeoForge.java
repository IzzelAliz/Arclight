package io.izzel.arclight.neoforge.mixin.core.world.level.block;

import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import io.izzel.arclight.common.bridge.core.world.level.block.FireBlockBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FireBlock.class)
public class FireBlockMixin_NeoForge {

    @Inject(method = "checkBurnOut", cancellable = true, require = 1, allow = 1,
        at = @At(value = "INVOKE", remap = false, target = "Lnet/minecraft/world/level/block/state/BlockState;onCaughtFire(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;)Z"))
    private void arclight$blockBurn(Level level, BlockPos pos, int chance, RandomSource random, int age, Direction face,
            CallbackInfo ci, @Local BlockState oldState, @Share(value = "source", namespace = "arclight:burn") LocalRef<BlockPos> source) {
        BlockPos sourcePos = pos.relative(face);
        if (!FireBlockBridge.allowBurn(level, pos, sourcePos, oldState)) {
            ci.cancel();
            return;
        }
        source.set(sourcePos);
    }
}
