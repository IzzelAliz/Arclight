package io.izzel.arclight.common.mixin.core.core.component;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Cancellable;
import com.llamalad7.mixinextras.sugar.Local;
import io.izzel.arclight.common.mod.server.block.DispenserBlockHooks.Transform;
import io.izzel.arclight.common.mod.util.DistValidate;
import net.minecraft.core.component.BlockTransformer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;
import org.bukkit.craftbukkit.event.CraftEventFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockTransformer.class)
public abstract class BlockTransformerMixin {

    // Only the overload which found a candidate reads the player, including on NeoForge.
    @ModifyExpressionValue(method = {
        "transformBlock(Lnet/minecraft/world/item/context/UseOnContext;)Lnet/minecraft/world/InteractionResult;",
        "transformBlock(Lnet/minecraft/world/item/context/UseOnContext;Lnet/minecraft/core/Holder;)Lnet/minecraft/world/InteractionResult;"
    }, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/context/UseOnContext;getPlayer()Lnet/minecraft/world/entity/player/Player;"), require = 1, allow = 1)
    private Player arclight$transform(Player player, @Local(argsOnly = true) UseOnContext context,
            @Local(ordinal = 1) BlockState updated, @Cancellable CallbackInfoReturnable<InteractionResult> cir) {
        if (context instanceof Transform transform) {
            if (!transform.dispense()) {
                cir.setReturnValue(InteractionResult.PASS);
            }
        } else if (player != null && DistValidate.isValid(context)
                && !CraftEventFactory.callEntityChangeBlockEvent(player, context.getClickedPos(), updated)) {
            if (context.getItemInHand().isStackable() && !player.hasInfiniteMaterials() && player instanceof ServerPlayer serverPlayer) {
                serverPlayer.containerMenu.sendAllDataToRemote();
            }
            cir.setReturnValue(InteractionResult.PASS);
        }
        return player;
    }
}
