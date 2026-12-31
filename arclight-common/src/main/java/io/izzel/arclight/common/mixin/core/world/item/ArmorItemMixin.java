package io.izzel.arclight.common.mixin.core.world.item;

import com.llamalad7.mixinextras.sugar.Cancellable;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import io.izzel.arclight.common.mod.server.block.DispenserBlockHooks;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior.DispenseResult;
import net.minecraft.core.dispenser.EquipDispenseBehavior;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.bukkit.craftbukkit.block.CraftBlock;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.bukkit.event.block.BlockDispenseArmorEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EquipDispenseBehavior.class)
public abstract class ArmorItemMixin {

    // This is after target/slot selection and NeoForge's canEquip check.
    @Redirect(method = "execute(Lnet/minecraft/core/dispenser/BlockSource;Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/core/dispenser/DispenseBehavior$DispenseResult;", require = 1, allow = 1,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;split(I)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack arclight$equip(ItemStack stack, int amount, BlockSource source, ItemStack dispensed,
            @Local(ordinal = 0) LivingEntity target, @Share("arclight$consumeArmor") LocalBooleanRef consume,
            @Cancellable CallbackInfoReturnable<DispenseResult> cir) {
        var original = CraftItemStack.asBukkitCopy(stack.copyWithCount(amount));
        var event = new BlockDispenseArmorEvent(CraftBlock.at(source.level(), source.pos()), original.clone(), target.bridge$getBukkitEntity());
        if (!event.callEvent()) {
            cir.setReturnValue(DispenseResult.failure());
            return ItemStack.EMPTY;
        }
        ItemStack replacement = CraftItemStack.asNMSCopy(event.getItem());
        if (event.getItem().equals(original)) {
            consume.set(true);
        } else if (DispenserBlockHooks.changedBehavior(source, dispensed, replacement)) {
            cir.setReturnValue(DispenserBlockHooks.redispense(source, replacement));
            return ItemStack.EMPTY;
        }
        return replacement;
    }

    @Inject(method = "execute(Lnet/minecraft/core/dispenser/BlockSource;Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/core/dispenser/DispenseBehavior$DispenseResult;", require = 1, allow = 1,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/core/dispenser/DispenseBehavior$DispenseResult;success(Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/core/dispenser/DispenseBehavior$DispenseResult$Success;"))
    private void arclight$consumeArmor(BlockSource source, ItemStack dispensed, CallbackInfoReturnable<DispenseResult> cir,
            @Share("arclight$consumeArmor") LocalBooleanRef consume) {
        if (consume.get()) {
            dispensed.shrink(1);
        }
    }
}
