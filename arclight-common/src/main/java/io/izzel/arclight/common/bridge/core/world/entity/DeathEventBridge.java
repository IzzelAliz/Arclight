package io.izzel.arclight.common.bridge.core.world.entity;

import java.util.Collection;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.item.ItemEntity;
import org.bukkit.event.entity.EntityDeathEvent;

public interface DeathEventBridge {
    void bridge$prepareDeathEvent(EntityDeathEvent event);
    void bridge$finishDeathEvent(EntityDeathEvent event, DamageSource source);
    boolean bridge$deathCancelled();
    boolean bridge$deathLootMoved();
    void bridge$collectSkulls(ServerLevel level, DamageSource source, Collection<ItemEntity> drops);
    Consumer<ItemEntity> bridge$deliverDeathDrops(Consumer<ItemEntity> action);
    void bridge$resetDeathEvent();
    void bridge$deferDeathChange(Runnable action);
    void bridge$setSilentDeath(boolean silent);
}
