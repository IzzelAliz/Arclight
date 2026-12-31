package io.izzel.arclight.common.mixin.core.core.dispenser;

import io.izzel.arclight.common.mod.server.block.DispenserBlockHooks;
import io.izzel.arclight.mixin.Decorate;
import io.izzel.arclight.mixin.DecorationOps;
import io.izzel.arclight.mixin.Local;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior.DispenseResult;
import net.minecraft.core.dispenser.EquipChestBehavior;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.animal.equine.AbstractChestedHorse;
import net.minecraft.world.item.ItemStack;
import org.bukkit.craftbukkit.block.CraftBlock;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.bukkit.event.block.BlockDispenseArmorEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EquipChestBehavior.class)
public abstract class EquipChestBehaviorMixin {

    @Decorate(method = "execute", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/SlotAccess;set(Lnet/minecraft/world/item/ItemStack;)Z"), require = 1, allow = 1)
    private boolean arclight$equipChest(SlotAccess slot, ItemStack dispensed, BlockSource source,
            @Local(ordinal = 0) AbstractChestedHorse horse, @Local(allocate = "arclightConsumeChest") boolean consume) throws Throwable {
        var original = CraftItemStack.asBukkitCopy(dispensed.copyWithCount(1));
        var event = new BlockDispenseArmorEvent(CraftBlock.at(source.level(), source.pos()), original.clone(), horse.bridge$getBukkitEntity());
        if (!event.callEvent()) {
            return (boolean) DecorationOps.cancel().invoke((DispenseResult) DispenseResult.stoppingFailure());
        }
        ItemStack replacement = CraftItemStack.asNMSCopy(event.getItem());
        consume = event.getItem().equals(original);
        DecorationOps.blackhole().invoke(consume);
        if (!consume && DispenserBlockHooks.changedBehavior(source, dispensed, replacement)) {
            return (boolean) DecorationOps.cancel().invoke(DispenserBlockHooks.redispense(source, replacement));
        }
        return (boolean) DecorationOps.callsite().invoke(slot, replacement);
    }

    @Decorate(method = "execute", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;shrink(I)V"), require = 1, allow = 1)
    private void arclight$consumeChest(ItemStack stack, int count, @Local(allocate = "arclightConsumeChest") boolean consume) throws Throwable {
        if (consume) {
            DecorationOps.callsite().invoke(stack, count);
        }
    }
}
