package io.izzel.arclight.forge.mixin.core.world.level.block;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.CrafterBlock;
import net.minecraftforge.items.IItemHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(CrafterBlock.class)
public abstract class CrafterBlockMixin_Forge {

    private static final String INSERT = "Lnet/minecraftforge/items/ItemHandlerHelper;insertItem(Lnet/minecraftforge/items/IItemHandler;Lnet/minecraft/world/item/ItemStack;Z)Lnet/minecraft/world/item/ItemStack;";

    @WrapOperation(
        method = "dispenseItem",
        at = {
            @At(value = "INVOKE", target = INSERT, ordinal = 0, remap = false),
            @At(value = "INVOKE", target = INSERT, ordinal = 1, remap = false)
        },
        require = 2, expect = 2, allow = 2
    )
    private ItemStack arclight$crafterHandlerFallback(IItemHandler handler, ItemStack stack, boolean simulate,
            Operation<ItemStack> original,
            @Share(value = "containerMoveCancelled", namespace = "arclight:crafter") LocalBooleanRef cancelled) {
        return cancelled.get() ? stack : original.call(handler, stack, simulate);
    }
}
