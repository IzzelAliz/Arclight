package io.izzel.arclight.common.mixin.core.core.dispenser;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Cancellable;
import com.llamalad7.mixinextras.sugar.Local;
import io.izzel.arclight.common.mod.server.block.DispenserBlockHooks.Transform;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.dispenser.DispenseBehavior.DispenseResult;
import net.minecraft.core.dispenser.TransformBlockDispenseBehavior;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TransformBlockDispenseBehavior.class)
public abstract class TransformBlockDispenseBehaviorMixin {

    @Redirect(method = "execute", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/context/UseOnContext;nonPlayer(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/item/context/UseOnContext;"), require = 1, allow = 1)
    private UseOnContext arclight$source(Level level, ItemStack stack, BlockHitResult hit, BlockSource source, ItemStack dispensed) {
        return new Transform(level, stack, hit, source, (DispenseBehavior) (Object) this);
    }

    @ModifyExpressionValue(method = "execute", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/component/BlockTransformer;transformBlock(Lnet/minecraft/world/item/context/UseOnContext;)Lnet/minecraft/world/InteractionResult;"), require = 1, allow = 1)
    private InteractionResult arclight$result(InteractionResult result, @Local(ordinal = 0) UseOnContext context,
            @Cancellable CallbackInfoReturnable<DispenseResult> cir) {
        if (context instanceof Transform transform && transform.result != null) {
            cir.setReturnValue(transform.result);
        }
        return result;
    }
}
