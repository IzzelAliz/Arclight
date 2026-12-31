package io.izzel.arclight.common.mixin.core.world.level.saveddata.maps;

import io.izzel.arclight.common.bridge.core.world.level.saveddata.maps.MapItemSavedDataBridge;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.bukkit.Bukkit;
import org.bukkit.craftbukkit.CraftServer;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.craftbukkit.map.CraftMapRenderer;
import org.bukkit.craftbukkit.map.CraftMapView;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;


@Mixin(MapItemSavedData.class)
public abstract class MapItemSavedDataMixin implements MapItemSavedDataBridge {

    // @formatter:off
    @Shadow public ResourceKey<Level> dimension;
    @Shadow @Final @Mutable public static Codec<MapItemSavedData> CODEC;
    @Shadow @Final private List<MapItemSavedData.HoldingPlayer> carriedBy;
    @Shadow @Final private Map<Player, MapItemSavedData.HoldingPlayer> carriedByPlayers;
    @Shadow @Final private Map<String, MapDecoration> decorations;
    @Shadow private int trackedDecorationCount;
    @Shadow protected abstract void removeDecoration(String key);
    @Shadow protected abstract void setDecorationsDirty();
    @Shadow private static boolean hasMapInvisibilityItemEquipped(Player player) { return false; }
    // @formatter:on

    private final Set<String> arclight$hiddenPlayerMarkers = new HashSet<>();
    public CraftMapView mapView;
    private CraftServer server;
    public UUID uniqueId;
    public MapId id;

    @Inject(method = "<init>(IIBZZZLnet/minecraft/resources/ResourceKey;)V", at = @At("RETURN"))
    public void arclight$init(int p_164768_, int p_164769_, byte p_164770_, boolean p_164771_, boolean p_164772_, boolean p_164773_, ResourceKey<Level> p_164774_, CallbackInfo ci) {
        this.mapView = new CraftMapView((MapItemSavedData) (Object) this);
        this.server = (CraftServer) Bukkit.getServer();
        this.bridge$updateUUID();
    }

    @Inject(method = "<clinit>", at = @At("RETURN"), require = 1)
    private static void arclight$codec(CallbackInfo ci) {
        // Keep the complete vanilla codec, extending its map with CraftBukkit's UUID fields.
        var vanilla = MapCodec.assumeMapUnsafe(CODEC);
        CODEC = RecordCodecBuilder.create(instance -> instance.group(
            vanilla.forGetter((MapItemSavedData data) -> data),
            Codec.LONG.optionalFieldOf("UUIDLeast", 0L).forGetter(data -> {
                UUID uuid = ((MapItemSavedDataBridge) data).bridge$updateUUID();
                return uuid == null ? 0L : uuid.getLeastSignificantBits();
            }),
            Codec.LONG.optionalFieldOf("UUIDMost", 0L).forGetter(data -> {
                UUID uuid = ((MapItemSavedDataBridge) data).bridge$updateUUID();
                return uuid == null ? 0L : uuid.getMostSignificantBits();
            })
        ).apply(instance, (data, least, most) -> {
            ((MapItemSavedDataBridge) data).bridge$resolveDimension(least, most);
            return data;
        }));
    }

    @Inject(method = "locked", at = @At("RETURN"), require = 1, allow = 1)
    private void arclight$stripPlayerMarkers(CallbackInfoReturnable<MapItemSavedData> cir) {
        var copy = (MapItemSavedDataMixin) (Object) cir.getReturnValue();
        var iterator = copy.decorations.values().iterator();
        while (iterator.hasNext()) {
            var decoration = iterator.next();
            if (CraftMapRenderer.isPlayerMarker(decoration.type())) {
                iterator.remove();
                if (decoration.type().value().trackCount()) {
                    copy.trackedDecorationCount--;
                }
            }
        }
    }

    @Inject(method = "tickCarriedBy", at = @At("RETURN"), require = 1, allow = 1)
    private void arclight$markerVisibility(Player player, ItemStack stack, ItemFrame frame, CallbackInfo ci) {
        if (frame != null) return;
        String name = player.getPlainTextName();
        if (hasMapInvisibilityItemEquipped(player) ? this.arclight$hiddenPlayerMarkers.add(name) : this.arclight$hiddenPlayerMarkers.remove(name)) {
            this.setDecorationsDirty();
        }
    }

    // The renderer filters each viewer separately. Keep the owner's marker on the shared map.
    @WrapWithCondition(method = "tickCarriedBy", require = 1, allow = 1,
        slice = @Slice(from = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/saveddata/maps/MapItemSavedData;hasMapInvisibilityItemEquipped(Lnet/minecraft/world/entity/player/Player;)Z"),
            to = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/decoration/ItemFrame;getPos()Lnet/minecraft/core/BlockPos;")),
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/saveddata/maps/MapItemSavedData;removeDecoration(Ljava/lang/String;)V"))
    private boolean arclight$keepPlayerMarker(MapItemSavedData map, String key) {
        return false;
    }

    @Inject(method = "removeDecoration", at = @At("HEAD"))
    private void arclight$forgetMarker(String key, CallbackInfo ci) {
        this.arclight$hiddenPlayerMarkers.remove(key);
    }

    @Override
    public boolean bridge$isMarkerHiddenFrom(String key, String viewerName) {
        return !key.equals(viewerName) && this.arclight$hiddenPlayerMarkers.contains(key);
    }

    @Override
    public void bridge$removeHolder(Player player) {
        var holder = this.carriedByPlayers.remove(player);
        if (holder != null) {
            this.carriedBy.remove(holder);
            this.removeDecoration(player.getPlainTextName());
        }
    }

    @Override
    public void bridge$resolveDimension(long least, long most) {
        // A loaded dimension wins even if the stored UUID points elsewhere (Spigot 1.21.11).
        for (org.bukkit.World world : this.server.getWorlds()) {
            if (((CraftWorld) world).getHandle().dimension() == this.dimension) {
                return;
            }
        }
        if (least != 0L && most != 0L) {
            CraftWorld world = (CraftWorld) Bukkit.getWorld(new UUID(most, least));
            if (world != null) {
                this.dimension = world.getHandle().dimension();
                this.uniqueId = world.getUID();
                return;
            }
        }
        throw new IllegalArgumentException("Invalid map dimension: " + this.dimension);
    }

    @Override
    public UUID bridge$updateUUID() {
        if (this.uniqueId == null) {
            for (org.bukkit.World world : this.server.getWorlds()) {
                CraftWorld cWorld = (CraftWorld) world;
                if (cWorld.getHandle().dimension() != this.dimension) continue;
                this.uniqueId = cWorld.getUID();
                break;
            }
        }
        return this.uniqueId;
    }

    @Override
    public MapId bridge$getId() {
        return this.id;
    }

    @Override
    public UUID bridge$getUniqueId() {
        return this.uniqueId;
    }

    @Override
    public void bridge$setUniqueId(UUID uniqueId) {
        this.uniqueId = uniqueId;
    }

    @Override
    public void bridge$markCanvasDirty(int x, int y) {
        for (MapItemSavedData.HoldingPlayer player : this.carriedBy) {
            player.markColorsDirty(x, y);
        }
    }

    @Override
    public void bridge$setId(MapId id) {
        this.id = id;
    }

    @Override
    public List<MapItemSavedData.HoldingPlayer> bridge$getCarriedBy() {
        return this.carriedBy;
    }

    @Override
    public CraftMapView bridge$getMapView() {
        return mapView;
    }
}
