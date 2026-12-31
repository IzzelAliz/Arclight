package io.izzel.arclight.common.mixin.core.world.item;

import io.izzel.arclight.common.mod.util.DistValidate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.context.UseOnContext;
import org.bukkit.craftbukkit.event.CraftEventFactory;
import org.bukkit.event.block.BlockIgniteEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FlintAndSteelItem.class)
public class FlintAndSteelItemMixin {

    @Inject(method = "useOn", cancellable = true, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;isClientSide()Z"), require = 1, allow = 1)
    private void arclight$lightBlock(UseOnContext context, CallbackInfoReturnable<InteractionResult> cir) {
        arclight$blockIgnite(context, context.getClickedPos(), cir);
    }

    @Inject(method = "useOn", cancellable = true, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/BaseFireBlock;getState(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"), require = 1, allow = 1)
    private void arclight$placeFire(UseOnContext context, CallbackInfoReturnable<InteractionResult> cir,
                                    @com.llamalad7.mixinextras.sugar.Local(ordinal = 1) BlockPos relativePos) {
        arclight$blockIgnite(context, relativePos, cir);
    }

    private static void arclight$blockIgnite(UseOnContext context, BlockPos pos, CallbackInfoReturnable<InteractionResult> cir) {
        if (!DistValidate.isValid(context)) return;
        Player player = context.getPlayer();
        if (CraftEventFactory.callBlockIgniteEvent(context.getLevel(), pos, BlockIgniteEvent.IgniteCause.FLINT_AND_STEEL, player).isCancelled()) {
            context.getItemInHand().hurtAndBreak(1, player, context.getHand().asEquipmentSlot());
            cir.setReturnValue(InteractionResult.PASS);
        }
    }
}
