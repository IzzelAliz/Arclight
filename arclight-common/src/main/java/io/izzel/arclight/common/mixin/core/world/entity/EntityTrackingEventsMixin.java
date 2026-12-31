package io.izzel.arclight.common.mixin.core.world.entity;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.izzel.arclight.common.bridge.core.entity.EntityBridge;
import io.izzel.arclight.common.bridge.core.server.level.ServerEntityBridge;
import io.izzel.arclight.common.bridge.core.server.level.ServerPlayerBridge;
import io.izzel.arclight.mixin.Decorate;
import io.papermc.paper.event.player.PlayerUntrackEntityEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoveSimulationType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Entity.class)
public abstract class EntityTrackingEventsMixin {

    // Only reached for entities with an update interval. The other branch sends a filtered teleport packet.
    @ModifyExpressionValue(method = "sendTeleportTransitionToPlayers", require = 1, allow = 1,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getMoveSimulationType()Lnet/minecraft/world/entity/MoveSimulationType;"))
    private MoveSimulationType arclight$syncTrackerOnTeleport(MoveSimulationType type, ServerLevel level) {
        if (type != MoveSimulationType.SERVER_AND_CLIENT) {
            var tracker = level.getChunkSource().chunkMap.entityMap.get(((Entity) (Object) this).getId());
            if (tracker != null) {
                ((ServerEntityBridge) tracker.serverEntity).bridge$onTeleport();
            }
        }
        return type;
    }

    // Paper owns this notification in Entity, not ServerEntity.removePairing:
    // direct stopSeenByPlayer calls must notify too, without replacing overrides
    // or moving NeoForge's onStopEntityTracking hook ahead of the remove packet.
    @Decorate(method = "stopSeenByPlayer(Lnet/minecraft/server/level/ServerPlayer;)V",
        inject = true, require = 1, allow = 1, at = @At("HEAD"))
    private void arclight$untrackEntity(ServerPlayer player) {
        if (PlayerUntrackEntityEvent.getHandlerList().getRegisteredListeners().length > 0) {
            new PlayerUntrackEntityEvent(((ServerPlayerBridge) player).bridge$getBukkitEntity(), ((EntityBridge) this).bridge$getBukkitEntity()).callEvent();
        }
    }
}
