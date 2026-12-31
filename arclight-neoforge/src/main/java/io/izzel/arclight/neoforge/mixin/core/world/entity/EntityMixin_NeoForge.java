package io.izzel.arclight.neoforge.mixin.core.world.entity;

import io.izzel.arclight.common.bridge.core.entity.EntityBridge;
import io.izzel.tools.product.Product;
import io.izzel.tools.product.Product4;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.extensions.IEntityExtension;
import net.neoforged.neoforge.entity.PartEntity;
import net.neoforged.neoforge.event.EventHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.Collection;

@Mixin(Entity.class)
public abstract class EntityMixin_NeoForge implements EntityBridge, IEntityExtension {

    @Shadow public abstract Level level();
    @Shadow public abstract void discard();
    @Shadow public abstract double getX();
    @Shadow public abstract double getY(double offset);
    @Shadow public abstract double getZ();

    @Redirect(method = "spawnAtLocation(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/entity/item/ItemEntity;", at = @At(value = "INVOKE", remap = false, ordinal = 0, target = "Lnet/minecraft/world/entity/Entity;captureDrops()Ljava/util/Collection;"))
    public Collection<ItemEntity> arclight$forceDrops(Entity entity) {
        Collection<ItemEntity> drops = entity.captureDrops();
        if (this.bridge$isForceDrops()) {
            drops = null;
        }
        return drops;
    }

    @Override
    public boolean bridge$forge$isPartEntity() {
        return (Object) this instanceof PartEntity<?>;
    }

    @Override
    public Entity bridge$forge$getParent() {
        return ((PartEntity<?>) (Object) this).getParent();
    }

    @Override
    public Entity[] bridge$forge$getParts() {
        return this.getParts();
    }

    @Override
    public Product4<Boolean, Double, Double, Double> bridge$onEntityTeleportCommand(ServerLevel level, double x, double y, double z) {
        var event = EventHooks.onEntityTeleportCommand((Entity) (Object) this, level, x, y, z);
        return Product.of(event.isCanceled(), event.getTargetX(), event.getTargetY(), event.getTargetZ());
    }
}
