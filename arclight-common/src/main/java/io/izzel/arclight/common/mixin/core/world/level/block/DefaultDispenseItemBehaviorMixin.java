package io.izzel.arclight.common.mixin.core.world.level.block;

import io.izzel.arclight.common.mod.server.block.DispenserBlockHooks;
import io.izzel.arclight.common.mod.server.block.DispenserBlockHooks.Drop;
import io.izzel.arclight.mixin.Decorate;
import io.izzel.arclight.mixin.DecorationOps;
import io.izzel.arclight.mixin.Local;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior.DispenseResult;
import net.minecraft.core.dispenser.DropItemDispenseBehavior;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.bukkit.craftbukkit.block.CraftBlock;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.bukkit.craftbukkit.util.CraftVector;
import org.bukkit.event.block.BlockDispenseEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(DropItemDispenseBehavior.class)
public abstract class DefaultDispenseItemBehaviorMixin {

    @Unique private static Drop arclight$drop;

    @Redirect(method = "execute(Lnet/minecraft/core/dispenser/BlockSource;Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/core/dispenser/DispenseBehavior$DispenseResult;", require = 1, allow = 1,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;split(I)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack arclight$preview(ItemStack stack, int amount) {
        return stack.copyWithCount(amount);
    }

    // The same helpers also emit overflow items without a dispenser slot or an event.
    @Decorate(method = "execute(Lnet/minecraft/core/dispenser/BlockSource;Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/core/dispenser/DispenseBehavior$DispenseResult;", require = 1, allow = 1,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/core/dispenser/DropItemDispenseBehavior;spawnItem(Lnet/minecraft/core/dispenser/BlockSource;Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/core/Direction;"))
    private Direction arclight$spawn(BlockSource source, ItemStack single, @Local(ordinal = 0) ItemStack original) throws Throwable {
        Drop previous = arclight$drop;
        Drop drop = new Drop(source, original, single);
        arclight$drop = drop;
        Direction direction;
        try {
            direction = (Direction) DecorationOps.callsite().invoke(source, single);
        } finally {
            arclight$drop = previous;
        }
        if (drop.result != null) {
            return (Direction) DecorationOps.cancel().invoke(drop.result);
        }
        return direction;
    }

    @Decorate(method = "spawnItem(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;ILnet/minecraft/core/Direction;Lnet/minecraft/core/Position;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"), require = 1, allow = 1)
    private static boolean arclight$dropEvent(Level level, Entity entity, @Local(ordinal = 0) ItemStack stack) throws Throwable {
        Drop drop = arclight$drop;
        if (drop != null && drop.single == stack && entity instanceof ItemEntity item) {
            arclight$drop = null;
            BlockDispenseEvent event = new BlockDispenseEvent(CraftBlock.at(level, drop.source.pos()),
                CraftItemStack.asBukkitCopy(stack), CraftVector.toBukkit(item.getDeltaMovement()));
            if (!event.callEvent()) {
                drop.result = DispenseResult.stoppingFailure();
                return false;
            }
            ItemStack replacement = CraftItemStack.asNMSCopy(event.getItem());
            if (DispenserBlockHooks.changedBehavior(drop.source, stack, replacement)) {
                drop.result = DispenserBlockHooks.redispense(drop.source, replacement);
                return false;
            }
            drop.original.shrink(1);
            item.setItem(replacement);
            item.setDeltaMovement(CraftVector.toVec3(event.getVelocity()));
        }
        return (boolean) DecorationOps.callsite().invoke(level, entity);
    }
}
