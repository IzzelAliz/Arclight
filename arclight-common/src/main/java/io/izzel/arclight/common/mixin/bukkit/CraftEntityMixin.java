package io.izzel.arclight.common.mixin.bukkit;

import io.izzel.arclight.common.mod.server.entity.EntityClassLookup;
import io.izzel.arclight.common.mod.server.world.AsyncChunkLoader;
import io.papermc.paper.entity.TeleportFlag;
import net.minecraft.world.entity.Entity;
import org.bukkit.Location;
import org.bukkit.craftbukkit.CraftServer;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.bukkit.craftbukkit.entity.CraftEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.concurrent.CompletableFuture;

@Mixin(value = CraftEntity.class, remap = false)
public abstract class CraftEntityMixin implements org.bukkit.entity.Entity {

    @Shadow protected Entity entity;
    @Shadow @Final protected CraftServer server;
    @Shadow protected abstract boolean teleport0(Location location, TeleportCause cause, TeleportFlag... flags);

    @Inject(method = "teleportAsync(Lorg/bukkit/Location;Lorg/bukkit/event/player/PlayerTeleportEvent$TeleportCause;[Lio/papermc/paper/entity/TeleportFlag;)Ljava/util/concurrent/CompletableFuture;",
        at = @At(value = "INVOKE", target = "Lorg/bukkit/Location;checkFinite()V", shift = At.Shift.AFTER), cancellable = true)
    private void arclight$teleportAsync(Location location, TeleportCause cause, TeleportFlag[] flags, CallbackInfoReturnable<CompletableFuture<Boolean>> cir) {
        var target = location.clone();
        var world = ((CraftWorld) target.getWorld()).getHandle();
        var captured = flags.clone();
        cir.setReturnValue(AsyncChunkLoader.teleport(world, this instanceof Player,
            () -> this.entity.getBoundingBoxAt(target.getX(), target.getY(), target.getZ()),
            () -> this.teleport0(target, cause, captured)));
    }

    // @Inject(method = "getEntity", cancellable = true, at = @At("HEAD"))
    // private static void arclight$fakePlayer(CraftServer server, Entity entity, CallbackInfoReturnable<CraftEntity> cir) {
    //     if (entity instanceof FakePlayer) {
    //         cir.setReturnValue(new ArclightFakePlayer(server, (FakePlayer) entity));
    //     }
    // }

    @Inject(method = "getEntity", cancellable = true, at = @At(value = "NEW", target = "java/lang/AssertionError"))
    private static void arclight$modEntity(CraftServer server, Entity entity, CallbackInfoReturnable<CraftEntity> cir) {
        var craftEntity = (CraftEntity) EntityClassLookup.getEntityTypeData(entity).convertFunction().apply(server, entity);
        cir.setReturnValue(craftEntity);
    }
}
