package io.izzel.arclight.common.mixin.core.world.level.block;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import net.minecraft.core.BlockPos;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IceBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.bukkit.craftbukkit.event.CraftEventFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(IceBlock.class)
public class IceBlockMixin {

    @Inject(method = "melt", cancellable = true, at = @At("HEAD"))
    public void arclight$blockFade(BlockState blockState, Level world, BlockPos blockPos, CallbackInfo ci,
                                   @Share("waterEvaporates") LocalBooleanRef waterEvaporates) {
        waterEvaporates.set(world.environmentAttributes().getValue(EnvironmentAttributes.WATER_EVAPORATES, blockPos));
        if (CraftEventFactory.callBlockFadeEvent(world, blockPos, waterEvaporates.get()
            ? Blocks.AIR.defaultBlockState() : ((IceBlock) (Object) this).meltsInto()).isCancelled()) {
            ci.cancel();
        }
    }

    @WrapOperation(method = "melt", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/attribute/EnvironmentAttributeSystem;getValue(Lnet/minecraft/world/attribute/EnvironmentAttribute;Lnet/minecraft/core/BlockPos;)Ljava/lang/Object;"), require = 1, allow = 1)
    private Object arclight$reuseEvaporation(EnvironmentAttributeSystem system, EnvironmentAttribute<?> attribute, BlockPos pos,
                                             Operation<Object> original, @Share("waterEvaporates") LocalBooleanRef waterEvaporates) {
        if (attribute == EnvironmentAttributes.WATER_EVAPORATES) {
            return waterEvaporates.get();
        }
        return original.call(system, attribute, pos);
    }
}
