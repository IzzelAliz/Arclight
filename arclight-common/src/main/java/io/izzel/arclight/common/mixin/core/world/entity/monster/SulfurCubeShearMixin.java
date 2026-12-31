package io.izzel.arclight.common.mixin.core.world.entity.monster;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.izzel.arclight.common.bridge.core.entity.EntityBridge;
import io.izzel.arclight.common.bridge.core.world.entity.ShearableBridge;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.cubemob.SulfurCube;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

@Mixin(SulfurCube.class)
public abstract class SulfurCubeShearMixin implements ShearableBridge {

    @Shadow private int pickupTimer;
    @Shadow private SoundEvent getEjectSound() { throw new AssertionError(); }

    @Unique private List<ItemStack> arclight$shearDrops;

    @Override
    public List<ItemStack> bridge$swapShearDrops(List<ItemStack> drops) {
        List<ItemStack> previous = this.arclight$shearDrops;
        this.arclight$shearDrops = drops;
        return previous;
    }

    @WrapOperation(method = "shear", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/cubemob/SulfurCube;spawnAtLocation(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/entity/item/ItemEntity;"), require = 1, allow = 1)
    private ItemEntity arclight$dropShearedItems(SulfurCube cube, ServerLevel level, ItemStack stack,
                                               Vec3 offset, Operation<ItemEntity> original) {
        List<ItemStack> drops = this.arclight$shearDrops;
        if (drops == null) {
            return original.call(cube, level, stack, offset);
        }
        this.arclight$shearDrops = List.of();
        var bridge = (EntityBridge) cube;
        boolean previous = bridge.bridge$isForceDrops();
        bridge.bridge$setForceDrops(true);
        try {
            for (ItemStack drop : drops) {
                if (!drop.isEmpty() && original.call(cube, level, drop, offset) != null) {
                    cube.playSound(this.getEjectSound());
                    this.pickupTimer = SulfurCube.PICKUP_TIMER_DURATION;
                }
            }
            // The native non-null tail would otherwise repeat the last ejection.
            return null;
        } finally {
            bridge.bridge$setForceDrops(previous);
        }
    }
}
