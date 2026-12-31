package io.izzel.arclight.common.mod.server.block;

import io.izzel.arclight.common.bridge.core.world.entity.LivingEntityBridge;
import io.izzel.arclight.common.bridge.core.world.entity.ShearableBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.dispenser.DispenseBehavior.DispenseResult;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.cow.MushroomCow;
import net.minecraft.world.entity.animal.golem.CopperGolem;
import net.minecraft.world.entity.animal.golem.SnowGolem;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.monster.cubemob.SulfurCube;
import net.minecraft.world.entity.monster.skeleton.Bogged;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.BlockHitResult;
import org.bukkit.craftbukkit.block.CraftBlock;
import org.bukkit.craftbukkit.event.CraftEventFactory;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.bukkit.event.block.BlockDispenseEvent;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

public final class DispenserBlockHooks {

    // The native result type is sealed. Only this exact instance skips the outer effects.
    private static final DispenseResult REDISPENSED = DispenseResult.success(ItemStack.EMPTY);

    public static boolean wasRedispensed(DispenseResult result) {
        return result == REDISPENSED;
    }

    public static boolean changedBehavior(BlockSource source, ItemStack current, ItemStack replacement) {
        var block = (DispenserBlock) source.state().getBlock();
        return !block.getDispenseMethods(source.level(), current).equals(block.getDispenseMethods(source.level(), replacement));
    }

    public static DispenseResult redispense(BlockSource source, ItemStack replacement) {
        var block = (DispenserBlock) source.state().getBlock();
        DispenseBehavior.dispense(block.getDispenseMethods(source.level(), replacement), source, replacement);
        return REDISPENSED;
    }

    public record Spawn(ItemStack item, Vector position, boolean shrink, DispenseResult result) {
    }

    public static Spawn prepareSpawn(BlockSource source, ItemStack stack, Vector position) {
        var original = CraftItemStack.asBukkitCopy(stack.copyWithCount(1));
        var event = new BlockDispenseEvent(CraftBlock.at(source.level(), source.pos()), original.clone(), position);
        if (!event.callEvent()) {
            return new Spawn(ItemStack.EMPTY, position, false, DispenseResult.stoppingFailure());
        }
        ItemStack selected = CraftItemStack.asNMSCopy(event.getItem());
        boolean shrink = event.getItem().equals(original);
        if (!shrink && changedBehavior(source, stack, selected)) {
            return new Spawn(selected, event.getVelocity(), false, redispense(source, selected));
        }
        return new Spawn(selected, event.getVelocity(), shrink, null);
    }

    public static final class Transform extends UseOnContext {
        private final BlockSource source;
        private final DispenseBehavior behavior;
        private boolean called;
        public DispenseResult result;

        public Transform(Level level, ItemStack item, BlockHitResult hit, BlockSource source, DispenseBehavior behavior) {
            super(level, null, InteractionHand.MAIN_HAND, item, hit);
            this.source = source;
            this.behavior = behavior;
        }

        public boolean dispense() {
            if (called) return true;
            called = true;
            result = CraftEventFactory.handleBlockDispenseEvent(source, getClickedPos(), getItemInHand(), behavior);
            return result == null;
        }
    }

    public static Ignition ignition;

    public static final class Ignition {
        public final BlockSource source;
        public final BlockPos pos;
        private final ItemStack item;
        private final DispenseBehavior behavior;
        public DispenseResult result;
        public boolean priming;

        public Ignition(BlockSource source, BlockPos pos, ItemStack item, DispenseBehavior behavior) {
            this.source = source;
            this.pos = pos;
            this.item = item;
            this.behavior = behavior;
        }

        public boolean dispense() {
            result = CraftEventFactory.handleBlockDispenseEvent(source, pos, item, behavior);
            return result == null;
        }
    }

    public static Shear shear;

    public static final class Shear {
        private final BlockSource source;
        private final ItemStack tool;
        private LivingEntity target;
        private ResourceKey<LootTable> table;
        private List<ItemStack> selected;
        private ShearableBridge equipment;
        private List<ItemStack> previous;
        private ItemStack currentDrop;

        public Shear(BlockSource source, ItemStack tool) {
            this.source = source;
            this.tool = tool;
        }

        public boolean select(Entity entity) {
            Class<?> type = entity.getClass();
            ResourceKey<LootTable> key = null;
            if (type == Sheep.class) key = BuiltInLootTables.SHEAR_SHEEP;
            else if (type == MushroomCow.class) key = BuiltInLootTables.SHEAR_MOOSHROOM;
            else if (type == SnowGolem.class) key = BuiltInLootTables.SHEAR_SNOW_GOLEM;
            else if (type == Bogged.class) key = BuiltInLootTables.BOGGED_SHEAR;

            List<ItemStack> drops = new ArrayList<>();
            if (key != null) {
                boolean split = type == Sheep.class || type == MushroomCow.class;
                ((LivingEntityBridge) entity).bridge$collectShearDrops(source.level(), key, tool, (level, stack) -> {
                    if (split) {
                        for (int i = 0; i < stack.getCount(); i++) drops.add(stack.copyWithCount(1));
                    } else {
                        drops.add(stack.copy());
                    }
                });
            } else if (entity instanceof LivingEntity living && (type == CopperGolem.class || type == SulfurCube.class)) {
                drops.add(living.getItemBySlot(type == CopperGolem.class ? CopperGolem.EQUIPMENT_SLOT_ANTENNA : EquipmentSlot.BODY).copy());
            }
            var event = CraftEventFactory.callBlockShearEntityEvent(entity, CraftBlock.at(source.level(), source.pos()),
                CraftItemStack.asBukkitMirror(tool), drops);
            if (event.isCancelled()) return false;

            // Unknown mod shearables keep their native drops; onSheared is not a preview API.
            if (key != null || type == CopperGolem.class || type == SulfurCube.class) {
                target = (LivingEntity) entity;
                table = key;
                selected = CraftItemStack.asNMSCopy(event.getDrops());
                if (key == null) {
                    equipment = (ShearableBridge) entity;
                    previous = equipment.bridge$swapShearDrops(selected);
                }
            }
            return true;
        }

        public boolean drop(LivingEntity entity, ServerLevel level, ResourceKey<LootTable> key, ItemInstance used,
                BiConsumer<ServerLevel, ItemStack> dropper) {
            if (target != entity || source.level() != level || tool != used || table != key) return false;
            table = null;
            try {
                for (ItemStack stack : selected) {
                    if (stack.isEmpty()) continue;
                    currentDrop = stack;
                    dropper.accept(level, stack);
                }
            } finally {
                currentDrop = null;
            }
            return true;
        }

        public boolean isSelected(Object entity, ItemStack stack) {
            return target == entity && currentDrop == stack;
        }

        public boolean isEquipment(Object entity, List<ItemStack> drops) {
            return target == entity && selected == drops;
        }

        public void restoreEquipment() {
            if (equipment != null) equipment.bridge$swapShearDrops(previous);
        }
    }

    public static final class Drop {
        public final BlockSource source;
        public final ItemStack original;
        public final ItemStack single;
        public DispenseResult result;

        public Drop(BlockSource source, ItemStack original, ItemStack single) {
            this.source = source;
            this.original = original;
            this.single = single;
        }
    }
}
