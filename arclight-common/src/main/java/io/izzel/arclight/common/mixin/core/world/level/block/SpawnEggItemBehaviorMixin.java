package io.izzel.arclight.common.mixin.core.world.level.block;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Cancellable;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import io.izzel.arclight.common.mod.server.block.DispenserBlockHooks;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior.DispenseResult;
import net.minecraft.core.dispenser.SpawnMobDispenseBehavior;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.TypedEntityData;
import org.bukkit.craftbukkit.block.CraftBlock;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.bukkit.event.block.BlockDispenseEvent;
import org.bukkit.util.Vector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SpawnMobDispenseBehavior.class)
public abstract class SpawnEggItemBehaviorMixin {

    // Resolve the event before the native spawn try/catch, not inside EntityType.spawn.
    @ModifyExpressionValue(method = "execute(Lnet/minecraft/core/dispenser/BlockSource;Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/core/dispenser/DispenseBehavior$DispenseResult;", require = 1, allow = 1,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/component/TypedEntityData;getType(Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/entity/EntityType;"))
    private EntityType<?> arclight$selectMob(EntityType<?> type, BlockSource source, ItemStack dispensed,
            @Share("arclight$spawnItem") LocalRef<ItemStack> selected, @Share("arclight$shrink") LocalBooleanRef shrink,
            @Cancellable CallbackInfoReturnable<DispenseResult> cir) {
        if (type == null) {
            return null;
        }
        ItemStack single = dispensed.copyWithCount(1);
        var original = CraftItemStack.asBukkitCopy(single);
        var event = new BlockDispenseEvent(CraftBlock.at(source.level(), source.pos()), original.clone(), new Vector());
        if (!event.callEvent()) {
            cir.setReturnValue(DispenseResult.stoppingFailure());
            return null;
        }
        if (event.getItem().equals(original)) {
            selected.set(single);
            shrink.set(true);
            return type;
        }
        ItemStack replacement = CraftItemStack.asNMSCopy(event.getItem());
        if (DispenserBlockHooks.changedBehavior(source, dispensed, replacement)) {
            cir.setReturnValue(DispenserBlockHooks.redispense(source, replacement));
            return null;
        }
        EntityType<?> replacementType = TypedEntityData.getType(replacement);
        if (replacementType == null) {
            cir.setReturnValue(DispenserBlockHooks.redispense(source, replacement.copy()));
            return null;
        }
        selected.set(replacement);
        return replacementType;
    }

    @ModifyArg(method = "execute(Lnet/minecraft/core/dispenser/BlockSource;Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/core/dispenser/DispenseBehavior$DispenseResult;", index = 1, require = 1, allow = 1,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/EntityType;spawn(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/EntitySpawnReason;ZZ)Lnet/minecraft/world/entity/Entity;"))
    private ItemStack arclight$spawnItem(ItemStack original, @Share("arclight$spawnItem") LocalRef<ItemStack> selected) {
        return selected.get();
    }

    @WrapWithCondition(method = "execute(Lnet/minecraft/core/dispenser/BlockSource;Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/core/dispenser/DispenseBehavior$DispenseResult;", require = 1, allow = 1,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;shrink(I)V"))
    private boolean arclight$consumeEgg(ItemStack stack, int count, @Share("arclight$shrink") LocalBooleanRef shrink) {
        return shrink.get();
    }
}
