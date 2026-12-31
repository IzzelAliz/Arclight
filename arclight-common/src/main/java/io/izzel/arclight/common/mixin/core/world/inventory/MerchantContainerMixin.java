package io.izzel.arclight.common.mixin.core.world.inventory;

import io.izzel.arclight.common.bridge.core.entity.EntityBridge;
import io.izzel.arclight.common.bridge.core.world.IInventoryBridge;
import io.izzel.arclight.common.bridge.core.world.inventory.MerchantContainerBridge;
import net.minecraft.core.NonNullList;
import net.minecraft.world.Container;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.inventory.MerchantContainer;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.trading.Merchant;
import org.bukkit.Location;
import org.bukkit.craftbukkit.entity.CraftAbstractVillager;
import org.bukkit.craftbukkit.entity.CraftHumanEntity;
import org.bukkit.craftbukkit.event.CraftEventFactory;
import org.bukkit.entity.HumanEntity;
import org.bukkit.inventory.InventoryHolder;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

@Mixin(MerchantContainer.class)
public abstract class MerchantContainerMixin implements IInventoryBridge, MerchantContainerBridge, Container {

    // @formatter:off
    @Shadow @Final private NonNullList<ItemStack> itemStacks;
    @Shadow @Final private Merchant merchant;
    // @formatter:on

    private List<HumanEntity> transaction = new ArrayList<>(); // Paper added
    private int maxStack = MAX_STACK;
    @Unique private MerchantMenu arclight$menu;

    @Override
    public void bridge$setMerchantMenu(MerchantMenu menu) {
        this.arclight$menu = menu;
    }

    @Inject(method = "updateSellItem()V", require = 2, allow = 2, at = {
        @At(value = "FIELD", target = "Lnet/minecraft/world/inventory/MerchantContainer;futureXp:I", opcode = Opcodes.PUTFIELD, ordinal = 0, shift = At.Shift.AFTER),
        @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/MerchantContainer;getItem(I)Lnet/minecraft/world/item/ItemStack;")
    })
    private void arclight$tradeResultUpdate(CallbackInfo ci) {
        if (this.arclight$menu != null) {
            CraftEventFactory.callTradeResultUpdateEvent(this.arclight$menu, (MerchantContainer) (Object) this);
        }
    }

    @Override
    public List<ItemStack> getContents() {
        return this.itemStacks;
    }

    @Override
    public void onOpen(CraftHumanEntity who) {
        this.transaction.add(who);
    }

    @Override
    public void onClose(CraftHumanEntity who) {
        this.transaction.remove(who);
        this.merchant.setTradingPlayer(null);
    }

    @Override
    public List<HumanEntity> getViewers() {
        return this.transaction;
    }

    @Override
    public InventoryHolder getOwner() {
        return this.merchant instanceof AbstractVillager ? ((CraftAbstractVillager) ((EntityBridge) this.merchant).bridge$getBukkitEntity()) : null;
    }

    @Override
    public void setOwner(InventoryHolder owner) { }

    @Override
    public int getMaxStackSize() {
        if (maxStack == 0) maxStack = MAX_STACK;
        return this.maxStack;
    }

    @Override
    public void setMaxStackSize(int size) {
        this.maxStack = size;
    }

    @Override
    public Location getLocation() {
        return this.merchant instanceof AbstractVillager ? ((EntityBridge) this.merchant).bridge$getBukkitEntity().getLocation() : null;
    }

    @Override
    public RecipeHolder<?> getCurrentRecipe() { return null; }

    @Override
    public void setCurrentRecipe(RecipeHolder<?> recipe) {
    }
}
