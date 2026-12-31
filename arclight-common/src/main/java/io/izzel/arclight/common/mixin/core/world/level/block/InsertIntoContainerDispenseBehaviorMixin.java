package io.izzel.arclight.common.mixin.core.world.level.block;

import io.izzel.arclight.common.bridge.core.world.IInventoryBridge;
import io.izzel.arclight.mixin.Decorate;
import io.izzel.arclight.mixin.DecorationOps;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.DispenseBehavior.DispenseResult;
import net.minecraft.core.dispenser.InsertIntoContainerDispenseBehavior;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import org.bukkit.Bukkit;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.inventory.Inventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(InsertIntoContainerDispenseBehavior.class)
public abstract class InsertIntoContainerDispenseBehaviorMixin {

    @Decorate(method = "execute(Lnet/minecraft/core/dispenser/BlockSource;Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/core/dispenser/DispenseBehavior$DispenseResult;", require = 1, allow = 1,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/entity/HopperBlockEntity;addItem(Lnet/minecraft/world/Container;Lnet/minecraft/world/Container;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/core/Direction;)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack arclight$moveItemEvent(Container from, Container to, ItemStack stack, Direction direction) throws Throwable {
        CraftItemStack craftItemStack = CraftItemStack.asCraftMirror(stack);
        Inventory destinationInventory = IInventoryBridge.getTransferInventory(to);
        InventoryMoveItemEvent event = new InventoryMoveItemEvent(IInventoryBridge.getTransferInventory(from), craftItemStack, destinationInventory, true);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            return (ItemStack) DecorationOps.cancel().invoke((DispenseResult) DispenseResult.stoppingFailure());
        }
        var result = (ItemStack) DecorationOps.callsite().invoke(from, to, CraftItemStack.asNMSCopy(event.getItem()), direction);
        if (result.isEmpty() && !event.getItem().equals(craftItemStack)) {
            return (ItemStack) DecorationOps.cancel().invoke((DispenseResult) DispenseResult.stoppingFailure());
        }
        return result;
    }
}
