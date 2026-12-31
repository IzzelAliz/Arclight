package io.izzel.arclight.common.mixin.core.core.dispenser;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Cancellable;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.dispenser.DispenseBehavior.DispenseResult;
import net.minecraft.core.dispenser.EquipSulfurCubeDispenseBehavior;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.cubemob.SulfurCube;
import net.minecraft.world.item.ItemStack;
import org.bukkit.craftbukkit.event.CraftEventFactory;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EquipSulfurCubeDispenseBehavior.class)
public abstract class EquipSulfurCubeDispenseBehaviorMixin {

    @WrapOperation(method = "execute", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/cubemob/SulfurCube;equipItem(Lnet/minecraft/world/item/ItemStack;)Z"), require = 1, allow = 1)
    private boolean arclight$equip(SulfurCube cube, ItemStack item, Operation<Boolean> original, BlockSource source,
            ItemStack dispensed, @Local(ordinal = 0) BlockPos pos, @Cancellable CallbackInfoReturnable<DispenseResult> cir) {
        if (cube.isBaby() || cube.isPrimed() || item.is(cube.getItemBySlot(EquipmentSlot.BODY).getItem())) {
            return false;
        }
        var event = CraftEventFactory.handleBlockDispenseEventInspectable(source, pos, dispensed, (DispenseBehavior) (Object) this);
        if (event.result != null) {
            cir.setReturnValue(event.result);
            return false;
        }
        ItemStack selected = CraftItemStack.asNMSCopy(event.getItem());
        return !selected.is(cube.getItemBySlot(EquipmentSlot.BODY).getItem()) && original.call(cube, selected);
    }
}
