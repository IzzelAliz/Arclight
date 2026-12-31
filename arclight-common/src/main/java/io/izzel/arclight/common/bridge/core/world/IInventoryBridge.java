package io.izzel.arclight.common.bridge.core.world;

import io.izzel.arclight.common.bridge.core.world.level.block.entity.BlockEntityBridge;
import io.izzel.arclight.common.mod.util.WrappedContents;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.bukkit.Location;
import org.bukkit.craftbukkit.entity.CraftHumanEntity;
import org.bukkit.craftbukkit.inventory.CraftInventory;
import org.bukkit.craftbukkit.inventory.CraftInventoryDoubleChest;
import org.bukkit.entity.HumanEntity;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.List;

public interface IInventoryBridge {

    int MAX_STACK = 99;

    default List<ItemStack> getContents() {
        return new WrappedContents((Container) this);
    }

    void onOpen(CraftHumanEntity who);

    void onClose(CraftHumanEntity who);

    List<HumanEntity> getViewers();

    InventoryHolder getOwner();

    void setOwner(InventoryHolder owner);

    void setMaxStackSize(int size);

    Location getLocation();

    default RecipeHolder<?> getCurrentRecipe() {
        return null;
    }

    default void setCurrentRecipe(RecipeHolder<?> recipe) {
    }

    static Inventory getTransferInventory(Container container) {
        if (container instanceof CompoundContainer compound) {
            return new CraftInventoryDoubleChest(compound);
        }
        if (container instanceof BlockEntityBridge blockEntity) {
            InventoryHolder owner = blockEntity.bridge$getOwner(false);
            return owner != null ? owner.getInventory() : new CraftInventory(container);
        }
        return ((IInventoryBridge) container).getOwnerInventory();
    }

    default Inventory getOwnerInventory() {
        InventoryHolder owner = this.getOwner();
        if (owner != null) {
            return owner.getInventory();
        } else {
            return new CraftInventory((Container) this);
        }
    }
}
