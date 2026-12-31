package io.izzel.arclight.common.mixin.core.core.dispenser;

import io.izzel.arclight.common.mod.server.block.DispenserBlockHooks;
import io.izzel.arclight.mixin.Decorate;
import io.izzel.arclight.mixin.DecorationOps;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.BrushArmadilloDispenseBehavior;
import net.minecraft.core.dispenser.DispenseBehavior.DispenseResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.armadillo.Armadillo;
import net.minecraft.world.item.ItemStack;
import org.bukkit.craftbukkit.block.CraftBlock;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.bukkit.event.block.BlockDispenseArmorEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BrushArmadilloDispenseBehavior.class)
public abstract class BrushArmadilloDispenseBehaviorMixin {

    @Decorate(method = "execute", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/animal/armadillo/Armadillo;brushOffScute(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;)Z"), require = 1, allow = 1)
    private boolean arclight$brushScute(Armadillo armadillo, Entity actor, ItemStack tool, BlockSource source) throws Throwable {
        if (armadillo.isBaby()) {
            return false;
        }
        var original = CraftItemStack.asBukkitCopy(tool);
        var event = new BlockDispenseArmorEvent(CraftBlock.at(source.level(), source.pos()), original.clone(), armadillo.bridge$getBukkitEntity());
        if (!event.callEvent()) {
            return (boolean) DecorationOps.cancel().invoke((DispenseResult) DispenseResult.stoppingFailure());
        }
        if (!event.getItem().equals(original)) {
            ItemStack replacement = CraftItemStack.asNMSCopy(event.getItem());
            if (DispenserBlockHooks.changedBehavior(source, tool, replacement)) {
                return (boolean) DecorationOps.cancel().invoke(DispenserBlockHooks.redispense(source, replacement));
            }
        }
        // Paper charges the original brush after an eligible, accepted attempt.
        boolean brushed = (boolean) DecorationOps.callsite().invoke(armadillo, actor, tool);
        return true;
    }
}
