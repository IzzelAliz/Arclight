package io.izzel.arclight.common.bridge.core.server.players;

import com.mojang.authlib.GameProfile;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerLoginPacketListenerImpl;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.bukkit.craftbukkit.CraftServer;
import org.bukkit.event.player.PlayerRespawnEvent;

import java.net.SocketAddress;
import java.util.List;

public interface PlayerListBridge {

    net.minecraft.stats.ServerStatsCounter bridge$getPlayerStats(GameProfile profile);

    void bridge$preparePlayerData(net.minecraft.network.Connection connection, ServerPlayer player, java.util.Optional<net.minecraft.nbt.CompoundTag> data);

    void bridge$setPlayers(List<ServerPlayer> players);

    default void bridge$reloadAdvancementData() {
        var manager = ((net.minecraft.server.players.PlayerList) (Object) this).getServer().getAdvancements();
        for (ServerPlayer player : this.bridge$getPlayers()) {
            player.getAdvancements().save();
            player.getAdvancements().reload(manager);
            player.getAdvancements().flushDirty(player, false);
        }
    }

    List<ServerPlayer> bridge$getPlayers();

    CraftServer bridge$getCraftServer();

    ServerPlayer bridge$canPlayerLogin(SocketAddress socketAddress, GameProfile gameProfile, ServerLoginPacketListenerImpl handler);

    void bridge$sendMessage(Component[] components);

    void bridge$pushRespawnCause(PlayerRespawnEvent.RespawnReason respawnReason);

    default boolean bridge$platform$onTravelToDimension(Player player, ResourceKey<Level> dimension) {
        return false;
    }

    default void bridge$platform$onPlayerChangedDimension(Player player, ResourceKey<Level> fromDim, ResourceKey<Level> toDim) {
    }

    default void bridge$platform$onPlayerRespawn(Player player, boolean endConquered) {
    }
}
