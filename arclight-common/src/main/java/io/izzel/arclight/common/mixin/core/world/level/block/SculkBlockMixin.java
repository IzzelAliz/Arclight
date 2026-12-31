package io.izzel.arclight.common.mixin.core.world.level.block;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SculkBlock;
import net.minecraft.world.level.block.SculkSpreader;
import net.minecraft.world.level.block.state.BlockState;
import org.bukkit.craftbukkit.event.CraftEventFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.Optional;
import java.util.function.Consumer;

@Mixin(SculkBlock.class)
public class SculkBlockMixin {

    @Redirect(method = "attemptUseCharge", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/LevelAccessor;setBlockAndUpdate(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z"))
    private boolean arclight$blockSpread(LevelAccessor level, BlockPos pos, BlockState state,
                                         SculkSpreader.ChargeCursor cursor, LevelAccessor sourceLevel, BlockPos source,
                                         net.minecraft.util.RandomSource random, SculkSpreader spreader, boolean spreadVein,
                                         @Share("arclight$spreadAccepted") LocalBooleanRef spreadAccepted) {
        boolean accepted = CraftEventFactory.handleBlockSpreadEvent(level, source, pos, state, Block.UPDATE_ALL);
        spreadAccepted.set(accepted);
        return accepted;
    }

    @WrapWithCondition(method = "attemptUseCharge", at = @At(value = "INVOKE", target = "Ljava/util/Optional;ifPresent(Ljava/util/function/Consumer;)V", remap = false), require = 1, allow = 1)
    private boolean arclight$spreadSound(Optional<Holder<SoundEvent>> sound, Consumer<Holder<SoundEvent>> playSound,
                                         @Share("arclight$spreadAccepted") LocalBooleanRef spreadAccepted) {
        return spreadAccepted.get();
    }
}
