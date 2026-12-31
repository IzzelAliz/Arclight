package io.izzel.arclight.common.mixin.core.world.inventory;

import io.izzel.arclight.common.bridge.core.world.IInventoryBridge;
import io.izzel.arclight.common.bridge.core.world.inventory.AbstractContainerMenuBridge;
import io.izzel.arclight.common.bridge.core.world.inventory.ContainerListenerInventorySlotBridge;
import io.izzel.arclight.common.mod.server.world.inventory.ArclightInventoryView;
import io.izzel.arclight.common.mod.util.Blackhole;
import io.izzel.arclight.mixin.Decorate;
import io.izzel.arclight.mixin.DecorationOps;
import io.izzel.arclight.mixin.Local;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ContainerListener;
import net.minecraft.world.inventory.ContainerSynchronizer;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.RemoteSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.bukkit.Bukkit;
import org.bukkit.craftbukkit.entity.CraftHumanEntity;
import org.bukkit.craftbukkit.inventory.CraftInventory;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.bukkit.event.Event;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.InventoryView;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.HashMap;
import java.util.Map;

@Mixin(AbstractContainerMenu.class)
public abstract class AbstractContainerMenuMixin implements AbstractContainerMenuBridge {

    // @formatter:off
    @Shadow private int quickcraftType;
    @Shadow @Final @javax.annotation.Nullable private MenuType<?> menuType;
    @Shadow private RemoteSlot remoteCarried;
    @Shadow public abstract ItemStack getCarried();
    @Shadow @javax.annotation.Nullable private ContainerSynchronizer synchronizer;
    @Shadow public abstract void setCarried(ItemStack p_150439_);
    @Shadow public NonNullList<Slot> slots;
    @Shadow public NonNullList<RemoteSlot> remoteSlots;
    @Shadow public abstract java.util.OptionalInt findSlot(net.minecraft.world.Container container, int slot);
    @Shadow protected abstract SlotAccess createCarriedSlotAccess();
    @Shadow private boolean suppressRemoteUpdates;

    protected boolean arclight$isSuppressingRemoteUpdates() {
        return this.suppressRemoteUpdates;
    }

    @Shadow public abstract void sendAllDataToRemote();
    @Shadow public abstract int incrementStateId();
    @Shadow protected abstract boolean tryItemClickBehaviourOverride(Player arg, ClickAction arg2, Slot arg3, ItemStack arg4, ItemStack arg5);
    @Shadow private static void dropOrPlaceInInventory(Player player, ItemStack carried) { throw new AssertionError(); }
    // @formatter:on

    @Override
    public void bridge$forceSlot(net.minecraft.world.Container container, int slot) {
        int index = this.findSlot(container, slot).orElse(-1);
        if (index == -1) {
            return;
        }
        ItemStack item = this.slots.get(index).getItem();
        this.remoteSlots.get(index).force(item);
        if (this.synchronizer != null) {
            this.synchronizer.sendSlotChange((AbstractContainerMenu) (Object) this, index, item.copy());
        }
    }

    protected boolean opened;

    public void startOpen() {
        this.opened = true;
    }

    @Override
    public void bridge$startOpen() {
        this.startOpen();
    }

    @Shadow @Final private static org.slf4j.Logger LOGGER;
    @Unique private java.util.function.Predicate<? super org.bukkit.entity.HumanEntity> arclight$validator;

    @Override
    public void bridge$setValidator(java.util.function.Predicate<? super org.bukkit.entity.HumanEntity> validator) {
        this.arclight$validator = validator;
    }

    @Override
    public boolean bridge$validateMenu(Player player) {
        if (this.arclight$validator == null) {
            return true;
        }
        try {
            return this.arclight$validator.test(player.getBukkitEntity());
        } catch (Exception e) {
            LOGGER.error("Exception testing validator of menu {} for player {}", this, player.getScoreboardName(), e);
            return false;
        }
    }

    public boolean checkReachable = true;
    private InventoryView bukkitView;

    public InventoryView getBukkitView() {
        if (bukkitView == null) {
            bukkitView = ArclightInventoryView.createInvView((AbstractContainerMenu) (Object) this);
        }
        return bukkitView;
    }

    public void transferTo(AbstractContainerMenu other, CraftHumanEntity player) {
        InventoryView source = this.getBukkitView();
        InventoryView destination = ((AbstractContainerMenuBridge) other).bridge$getBukkitView();
        ((IInventoryBridge) ((CraftInventory) source.getTopInventory()).getInventory()).onClose(player);
        ((IInventoryBridge) ((CraftInventory) source.getBottomInventory()).getInventory()).onClose(player);
        ((IInventoryBridge) ((CraftInventory) destination.getTopInventory()).getInventory()).onOpen(player);
        ((IInventoryBridge) ((CraftInventory) destination.getBottomInventory()).getInventory()).onOpen(player);
    }

    private Component title;

    public Component getTitle() {
        if (this.title == null) {
            if (this.menuType != null && BuiltInRegistries.MENU.getKey(this.menuType) != null) {
                var key = BuiltInRegistries.MENU.getKey(this.menuType);
                return Component.translatable(key.toString());
            } else {
                return Component.translatable(this.toString());
            }
        }
        return this.title;
    }

    public void setTitle(Component title) {
        if (this.title == null) {
            if (title == null) {
                this.title = getTitle();
            } else {
                this.title = title;
            }
        }
    }

    @Override
    public void bridge$broadcastCarriedItem() {
        this.broadcastCarriedItem();
    }

    public void broadcastCarriedItem() {
        ItemStack carried = this.getCarried().copy();
        this.remoteCarried.force(carried);
        if (this.synchronizer != null) {
            this.synchronizer.sendCarriedChange((AbstractContainerMenu) (Object) this, carried);
        }
    }

    @Decorate(method = "triggerSlotListeners(ILnet/minecraft/world/item/ItemStack;Ljava/util/function/Supplier;)V",
        require = 1, allow = 1,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/ContainerListener;slotChanged(Lnet/minecraft/world/inventory/AbstractContainerMenu;ILnet/minecraft/world/item/ItemStack;)V"))
    private void arclight$inventorySlotCallback(ContainerListener listener, AbstractContainerMenu container, int rawSlot, ItemStack stack,
                                                @Local(ordinal = 1) ItemStack previous) throws Throwable {
        // The native method already stored newItem in lastSlots. Capture its
        // localExpected (ItemStack ordinal 1), not that newly committed value.
        ContainerListenerInventorySlotBridge bridge = listener instanceof ContainerListenerInventorySlotBridge inventoryListener
            ? inventoryListener : null;
        ContainerListenerInventorySlotBridge.SlotChange enclosing = bridge == null ? null
            : bridge.bridge$swapInventorySlotChange(new ContainerListenerInventorySlotBridge.SlotChange(container, rawSlot, previous));
        try {
            // Preserve every native/mod listener, including the player listener;
            // its dedicated mixin consumes only the advancement decision.
            DecorationOps.callsite().invoke(listener, container, rawSlot, stack);
        } finally {
            if (bridge != null) {
                bridge.bridge$swapInventorySlotChange(enclosing);
            }
        }
    }

    @Decorate(method = "doClick", inject = true, at = @At(value = "INVOKE", ordinal = 1, target = "Ljava/util/Set;iterator()Ljava/util/Iterator;"))
    private void arclight$initDraggedSlots(@Local(allocate = "draggedSlots") Map<Integer, ItemStack> draggedSlots) throws Throwable {
        draggedSlots = new HashMap<>();
        DecorationOps.blackhole().invoke(draggedSlots);
    }

    @Decorate(method = "doClick", at = @At(value = "INVOKE", ordinal = 0, target = "Lnet/minecraft/world/inventory/Slot;setByPlayer(Lnet/minecraft/world/item/ItemStack;)V"))
    private void arclight$captureDragged(Slot instance, ItemStack itemStack, @Local(allocate = "draggedSlots") Map<Integer, ItemStack> draggedSlots) throws Throwable {
        if (draggedSlots != null) {
            draggedSlots.put(instance.index, itemStack);
        } else {
            DecorationOps.callsite().invoke(instance, itemStack);
        }
    }

    @Decorate(method = "doClick", at = @At(value = "INVOKE", ordinal = 0, target = "Lnet/minecraft/world/inventory/AbstractContainerMenu;setCarried(Lnet/minecraft/world/item/ItemStack;)V"), require = 1, allow = 1)
    private void arclight$captureEnd(AbstractContainerMenu menu, ItemStack carried,
                                     @Local(ordinal = 0) Player player,
                                     @Local(allocate = "draggedSlots") Map<Integer, ItemStack> draggedSlots) throws Throwable {
        if (draggedSlots == null) {
            DecorationOps.callsite().invoke(menu, carried);
            return;
        }
        InventoryView view = this.getBukkitView();
        org.bukkit.inventory.ItemStack newCursor = CraftItemStack.asCraftMirror(carried);
        Map<Integer, org.bukkit.inventory.ItemStack> eventMap = new HashMap<>();
        for (Map.Entry<Integer, ItemStack> entry : draggedSlots.entrySet()) {
            eventMap.put(entry.getKey(), CraftItemStack.asBukkitCopy(entry.getValue()));
        }
        ItemStack oldCursor = this.getCarried();
        this.setCarried(CraftItemStack.asNMSCopy(newCursor));
        InventoryDragEvent event = new InventoryDragEvent(view, newCursor.getType() != org.bukkit.Material.AIR ? newCursor : null, CraftItemStack.asBukkitCopy(oldCursor), this.quickcraftType == 1, eventMap);
        Bukkit.getPluginManager().callEvent(event);
        if (event.getResult() != Event.Result.DENY) {
            for (Map.Entry<Integer, ItemStack> dslot : draggedSlots.entrySet()) {
                menu.getSlot(dslot.getKey()).setByPlayer(dslot.getValue());
            }
            this.setCarried(CraftItemStack.asNMSCopy(event.getCursor()));
        } else {
            this.setCarried(oldCursor);
        }
        if (player instanceof ServerPlayer) {
            this.sendAllDataToRemote();
        }
    }

    @Inject(method = "doClick", at = @At(value = "INVOKE", ordinal = 0, target = "Lnet/minecraft/world/entity/player/Player;drop(Lnet/minecraft/world/item/ItemStack;ZLnet/minecraft/util/Prediction;)Lnet/minecraft/world/entity/item/ItemEntity;"),
        slice = @Slice(from = @At(value = "FIELD", target = "Lnet/minecraft/world/inventory/ClickAction;PRIMARY:Lnet/minecraft/world/inventory/ClickAction;")))
    private void arclight$clearBeforeDrop(int i, int j, ContainerInput containerInput, Player player, CallbackInfo ci) {
        this.setCarried(ItemStack.EMPTY);
    }

    @Decorate(method = "doClick", at = @At(value = "INVOKE", ordinal = 0, target = "Lnet/minecraft/world/inventory/AbstractContainerMenu;setCarried(Lnet/minecraft/world/item/ItemStack;)V"),
        slice = @Slice(from = @At(value = "FIELD", target = "Lnet/minecraft/world/inventory/ClickAction;PRIMARY:Lnet/minecraft/world/inventory/ClickAction;")))
    private void arclight$skipAfterDrop(AbstractContainerMenu instance, ItemStack itemStack) throws Throwable {
        if (Blackhole.actuallyFalse()) {
            DecorationOps.callsite().invoke(instance, itemStack);
        }
    }

    /**
     * @author IzzelAliz
     * @reason
     */
    @Overwrite
    public void removed(Player player) {
        if (player instanceof ServerPlayer) {
            ItemStack itemstack = this.getCarried();

            if (!itemstack.isEmpty()) {
                this.setCarried(ItemStack.EMPTY); // CraftBukkit - SPIGOT-4556 - from below
                dropOrPlaceInInventory(player, itemstack);
                // this.setCarried(ItemStack.EMPTY); // CraftBukkit - moved up
            }
        }
    }

    @Override
    public boolean bridge$isCheckReachable() {
        return checkReachable;
    }

    @Override
    public void bridge$setCheckReachable(boolean checkReachable) {
        this.checkReachable = checkReachable;
    }

    @Override
    public InventoryView bridge$getBukkitView() {
        return getBukkitView();
    }

    @Override
    public void bridge$transferTo(AbstractContainerMenu other, CraftHumanEntity player) {
        transferTo(other, player);
    }

    @Override
    public Component bridge$getTitle() {
        return getTitle();
    }

    @Override
    public void bridge$setTitle(Component title) {
        setTitle(title);
    }

    public void forceSlot(net.minecraft.world.Container container, int slot) {
        this.bridge$forceSlot(container, slot);
    }

}
