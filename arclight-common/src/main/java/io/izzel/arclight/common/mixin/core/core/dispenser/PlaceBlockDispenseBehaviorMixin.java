package io.izzel.arclight.common.mixin.core.core.dispenser;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Cancellable;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import io.izzel.arclight.common.mod.server.block.DispenserBlockHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior.DispenseResult;
import net.minecraft.core.dispenser.PlaceBlockDispenseBehavior;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import org.bukkit.craftbukkit.util.CraftVector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlaceBlockDispenseBehavior.class)
public abstract class PlaceBlockDispenseBehaviorMixin {

    // Intercept the face selection outside the native placement exception handler.
    @ModifyExpressionValue(method = "execute", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;isEmptyBlock(Lnet/minecraft/core/BlockPos;)Z"), require = 1, allow = 1)
    private boolean arclight$select(boolean empty, BlockSource source, ItemStack dispensed, @Local(ordinal = 0) BlockPos pos,
            @Local(ordinal = 0) LocalRef<BlockItem> block, @Share("placed") LocalRef<ItemStack> placed,
            @Cancellable CallbackInfoReturnable<DispenseResult> cir) {
        var event = DispenserBlockHooks.prepareSpawn(source, dispensed, CraftVector.toBukkit(pos));
        if (event.result() != null) {
            cir.setReturnValue(event.result());
        } else if (event.item().getItem() instanceof BlockItem selected) {
            block.set(selected);
            placed.set(event.item());
        } else {
            cir.setReturnValue(DispenserBlockHooks.redispense(source, event.item()));
        }
        return empty;
    }

    @ModifyArg(method = "execute", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/context/DirectionalPlaceContext;<init>(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/core/Direction;)V"), index = 3, require = 1, allow = 1)
    private ItemStack arclight$placedItem(ItemStack original, @Share("placed") LocalRef<ItemStack> placed) {
        return placed.get();
    }

    @Inject(method = "execute", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/dispenser/DispenseBehavior$DispenseResult;success(Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/core/dispenser/DispenseBehavior$DispenseResult$Success;"), require = 1, allow = 1)
    private void arclight$consume(BlockSource source, ItemStack dispensed, CallbackInfoReturnable<DispenseResult> cir) {
        dispensed.shrink(1);
    }
}
