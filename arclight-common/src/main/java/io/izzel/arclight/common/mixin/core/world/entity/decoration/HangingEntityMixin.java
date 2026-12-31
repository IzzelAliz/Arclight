package io.izzel.arclight.common.mixin.core.world.entity.decoration;

import io.izzel.arclight.common.mod.server.event.ArclightEventFactory;
import io.izzel.arclight.mixin.Decorate;
import io.izzel.arclight.mixin.DecorationOps;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(HangingEntity.class)
public abstract class HangingEntityMixin extends BlockAttachedEntityMixin {

    @Decorate(method = "spawnAtLocation(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;F)Lnet/minecraft/world/entity/item/ItemEntity;",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"),
        require = 1, allow = 1)
    private boolean arclight$dropItem(Level level, Entity item) throws Throwable {
        if (this.arclight$spawnNoAdd) {
            return true;
        }
        if (!ArclightEventFactory.callEntityDropItemEvent(this, (ItemEntity) item)) {
            return (boolean) DecorationOps.cancel().invoke((ItemEntity) null);
        }
        return (boolean) DecorationOps.callsite().invoke(level, item);
    }
}
