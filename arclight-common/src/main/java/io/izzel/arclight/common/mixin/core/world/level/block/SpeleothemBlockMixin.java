package io.izzel.arclight.common.mixin.core.world.level.block;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.izzel.arclight.common.bridge.core.world.damagesource.DamageSourceBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SpeleothemBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SpeleothemThickness;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import org.bukkit.craftbukkit.block.CraftBlock;
import org.bukkit.craftbukkit.event.CraftEventFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import static net.minecraft.world.level.block.SpeleothemBlock.THICKNESS;
import static net.minecraft.world.level.block.SpeleothemBlock.TIP_DIRECTION;
import static net.minecraft.world.level.block.SpeleothemBlock.WATERLOGGED;

@Mixin(SpeleothemBlock.class)
public class SpeleothemBlockMixin {

    @ModifyExpressionValue(method = "fallOnDamage", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/damagesource/DamageSources;stalagmite()Lnet/minecraft/world/damagesource/DamageSource;"))
    private DamageSource arclight$blockDamage(DamageSource source, @Local(argsOnly = true) Level level, @Local(argsOnly = true) BlockPos pos) {
        return ((DamageSourceBridge) source).bridge$directBlock(CraftBlock.at(level, pos));
    }

    @Inject(method = "onProjectileHit", cancellable = true, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;destroyBlock(Lnet/minecraft/core/BlockPos;Z)Z"))
    private void arclight$projectile(Level level, BlockState state, BlockHitResult hitResult, Projectile projectile, CallbackInfo ci) {
        if (!CraftEventFactory.callEntityChangeBlockEvent(projectile, hitResult.getBlockPos(), state.getFluidState().createLegacyBlock())) {
            ci.cancel();
        }
    }

    @Redirect(method = "createMergedTips", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/SpeleothemBlock;createSpeleothem(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;Lnet/minecraft/world/level/block/state/properties/SpeleothemThickness;)V"))
    private void arclight$changeBlock1(SpeleothemBlock receiver, LevelAccessor level, BlockPos pos, Direction direction, SpeleothemThickness thickness,
                                       BlockState p_154231_, LevelAccessor p_154232_, BlockPos source) {
        var state = receiver.defaultBlockState().setValue(TIP_DIRECTION, direction).setValue(THICKNESS, thickness).setValue(WATERLOGGED, level.getFluidState(pos).isSourceOfType(Fluids.WATER));
        CraftEventFactory.handleBlockSpreadEvent(level, source, pos, state, Block.UPDATE_ALL);
    }

    @Redirect(method = "grow", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/SpeleothemBlock;createSpeleothem(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;Lnet/minecraft/world/level/block/state/properties/SpeleothemThickness;)V"))
    private void arclight$changeBlock2(SpeleothemBlock receiver, LevelAccessor level, BlockPos pos, Direction direction, SpeleothemThickness thickness,
                                       ServerLevel p_154036_, BlockPos source, Direction p_154038_) {
        var state = receiver.defaultBlockState().setValue(TIP_DIRECTION, direction).setValue(THICKNESS, thickness).setValue(WATERLOGGED, level.getFluidState(pos).isSourceOfType(Fluids.WATER));
        CraftEventFactory.handleBlockSpreadEvent(level, source, pos, state, Block.UPDATE_ALL);
    }
}
