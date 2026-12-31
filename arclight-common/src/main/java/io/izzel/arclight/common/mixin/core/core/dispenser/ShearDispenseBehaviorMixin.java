package io.izzel.arclight.common.mixin.core.core.dispenser;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.izzel.arclight.common.mod.server.block.DispenserBlockHooks;
import io.izzel.arclight.mixin.Decorate;
import io.izzel.arclight.mixin.DecorationOps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior.DispenseResult;
import net.minecraft.core.dispenser.ShearDispenseBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import org.bukkit.craftbukkit.block.CraftBlock;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.bukkit.event.block.BlockDispenseEvent;
import org.bukkit.util.Vector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ShearDispenseBehavior.class)
public abstract class ShearDispenseBehaviorMixin {

    // NeoForge can harvest a block before the vanilla beehive check.
    @Inject(method = "execute", at = @At(value = "INVOKE_ASSIGN", target = "Lnet/minecraft/core/BlockPos;relative(Lnet/minecraft/core/Direction;)Lnet/minecraft/core/BlockPos;"),
        cancellable = true, require = 1, allow = 1)
    private void arclight$dispense(BlockSource source, ItemStack tool, CallbackInfoReturnable<DispenseResult> cir) {
        var original = CraftItemStack.asBukkitMirror(tool);
        var event = new BlockDispenseEvent(CraftBlock.at(source.level(), source.pos()), original.clone(), new Vector());
        if (!event.callEvent()) {
            cir.setReturnValue(DispenseResult.stoppingFailure());
        } else if (!event.getItem().equals(original)) {
            ItemStack replacement = CraftItemStack.asNMSCopy(event.getItem());
            if (DispenserBlockHooks.changedBehavior(source, tool, replacement)) {
                cir.setReturnValue(DispenserBlockHooks.redispense(source, replacement));
            }
        }
    }

    @Decorate(method = "execute", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/dispenser/ShearDispenseBehavior;tryShearEntity(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/item/ItemStack;)Z"), require = 1, allow = 1)
    private boolean arclight$entities(ServerLevel level, BlockPos pos, ItemStack tool, BlockSource source) throws Throwable {
        var previous = DispenserBlockHooks.shear;
        var shear = new DispenserBlockHooks.Shear(source, tool);
        DispenserBlockHooks.shear = shear;
        try {
            return (boolean) DecorationOps.callsite().invoke(level, pos, tool);
        } finally {
            DispenserBlockHooks.shear = previous;
            shear.restoreEquipment();
        }
    }

    // A veto follows the native not-ready branch, not a failure of the entire dispenser.
    @ModifyExpressionValue(method = "tryShearEntity", at = {
        @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Shearable;readyForShearing()Z"),
        @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/common/IShearable;isShearable(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)Z", remap = false)
    }, require = 1, allow = 1)
    private static boolean arclight$select(boolean ready, @Local(ordinal = 0) Entity entity) {
        var shear = DispenserBlockHooks.shear;
        return ready && (shear == null || shear.select(entity));
    }
}
