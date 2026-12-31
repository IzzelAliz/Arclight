package io.izzel.arclight.common.mod.server.world;

import io.izzel.arclight.common.bridge.core.server.level.ChunkMapBridge;
import io.izzel.arclight.common.bridge.core.server.level.DistanceManagerBridge;
import io.izzel.arclight.common.bridge.core.world.level.chunk.LevelChunkBridge;
import io.izzel.arclight.common.bridge.core.world.server.ChunkHolderBridge;
import io.izzel.arclight.common.bridge.core.world.server.ServerChunkProviderBridge;
import io.izzel.arclight.common.mod.server.ArclightServer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ChunkLevel;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;
import org.bukkit.Chunk;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Consumer;
import java.util.function.BiFunction;
import java.util.function.Supplier;

public final class AsyncChunkLoader {

    private static final TicketType CHUNK_LOAD = Objects.requireNonNull(BuiltInRegistries.TICKET_TYPE.getValue(Identifier.withDefaultNamespace("chunk_load")));
    private static final TicketType POST_TELEPORT = Objects.requireNonNull(BuiltInRegistries.TICKET_TYPE.getValue(Identifier.withDefaultNamespace("post_teleport")));
    private static final int FULL = ChunkLevel.byStatus(ChunkStatus.FULL);
    private static final int EMPTY = ChunkLevel.byStatus(ChunkStatus.EMPTY);

    private final ServerLevel world;
    private final Executor main;
    private final boolean urgent;
    private final List<ChunkPos> tickets = new ArrayList<>();
    private final List<ChunkHolder> boosted = new ArrayList<>();
    private ChunkPos probe;

    private AsyncChunkLoader(ServerLevel world, boolean urgent) {
        this.world = world;
        var server = world.getServer();
        // Never run a plugin callback inline while the distance manager is promoting a holder.
        this.main = task -> server.schedule(server.wrapRunnable(task));
        this.urgent = urgent;
    }

    public static void load(ServerLevel world, int x, int z, boolean generate, boolean urgent, Consumer<? super Chunk> callback) {
        var request = new AsyncChunkLoader(world, urgent);
        var pos = new ChunkPos(x, z);
        request.run(() -> request.loadOne(pos, generate), (chunk, error) -> {
            if (error != null) {
                logFailure(error);
            }
            callback.accept(chunk == null ? null : ((LevelChunkBridge) chunk).bridge$getBukkitChunk());
            return null;
        }).exceptionally(AsyncChunkLoader::logFailure);
    }

    private CompletableFuture<LevelChunk> loadOne(ChunkPos pos, boolean generate) {
        if (!pos.isValid()) {
            return CompletableFuture.completedFuture(null);
        }
        if (generate) {
            return this.full(List.of(pos));
        }
        return this.generated(pos).thenComposeAsync(exists -> exists
            ? this.full(List.of(pos)) : CompletableFuture.completedFuture(null), this.main);
    }

    public static void loadArea(ServerLevel world, int minX, int minZ, int maxX, int maxZ, boolean urgent, Runnable callback) {
        var request = new AsyncChunkLoader(world, urgent);
        request.run(() -> request.full(area(minX, minZ, maxX, maxZ)), (chunk, error) -> {
            if (error == null) {
                callback.run();
            } else {
                logFailure(error);
            }
            return null;
        }).exceptionally(AsyncChunkLoader::logFailure);
    }

    public static CompletableFuture<Boolean> teleport(ServerLevel world, boolean urgent, Supplier<AABB> bounds, Supplier<Boolean> teleport) {
        var request = new AsyncChunkLoader(world, urgent);
        return request.run(() -> {
            AABB box = bounds.get();
            return request.full(area((Mth.floor(box.minX - 1.0E-7) - 3) >> 4, (Mth.floor(box.minZ - 1.0E-7) - 3) >> 4,
                (Mth.floor(box.maxX + 1.0E-7) + 3) >> 4, (Mth.floor(box.maxZ + 1.0E-7) + 3) >> 4));
        }, (chunk, error) -> {
            if (error != null) {
                throw new java.util.concurrent.CompletionException(error);
            }
            var manager = request.manager();
            for (var pos : request.tickets) {
                manager.bridge$addTicketAtLevel(POST_TELEPORT, pos, FULL, null);
            }
            return teleport.get();
        });
    }

    private static List<ChunkPos> area(int minX, int minZ, int maxX, int maxZ) {
        if (minX > maxX || minZ > maxZ || !ChunkPos.isValid(minX, minZ) || !ChunkPos.isValid(maxX, maxZ)) {
            throw new IllegalArgumentException("Invalid chunk range");
        }
        return ChunkPos.rangeClosed(new ChunkPos(minX, minZ), new ChunkPos(maxX, maxZ)).toList();
    }

    private DistanceManagerBridge manager() {
        return (DistanceManagerBridge) this.world.getChunkSource().chunkMap.getDistanceManager();
    }

    private ChunkHolder holder(ServerChunkCache cache, ChunkPos pos) {
        var holder = ((ChunkMapBridge) cache.chunkMap).bridge$chunkHolderAt(pos.pack());
        if (holder == null) {
            throw new IllegalStateException("No chunk holder after ticket for " + pos);
        }
        if (this.urgent) {
            ((ChunkHolderBridge) holder).bridge$setAsyncLoadUrgent(true);
            this.boosted.add(holder);
        }
        return holder;
    }

    private CompletableFuture<Boolean> generated(ChunkPos pos) {
        var cache = this.world.getChunkSource();
        var manager = this.manager();
        manager.bridge$addTicketAtLevel(CHUNK_LOAD, pos, EMPTY, this);
        this.probe = pos;
        ((ServerChunkProviderBridge) cache).bridge$tickDistanceManager();
        var future = this.holder(cache, pos).scheduleChunkGenerationTask(ChunkStatus.EMPTY, cache.chunkMap);
        cache.chunkMap.runGenerationTasks();
        return future.thenApplyAsync(result -> {
            var chunk = result.orElse(null);
            return chunk != null && chunk.getPersistedStatus().isOrAfter(ChunkStatus.FULL);
        }, this.main);
    }

    private CompletableFuture<LevelChunk> full(List<ChunkPos> positions) {
        var cache = this.world.getChunkSource();
        var manager = this.manager();
        for (var pos : positions) {
            manager.bridge$addTicketAtLevel(CHUNK_LOAD, pos, FULL, this);
            this.tickets.add(pos);
        }
        ((ServerChunkProviderBridge) cache).bridge$tickDistanceManager();
        var loads = new ArrayList<CompletableFuture<LevelChunk>>(positions.size());
        for (var pos : positions) {
            loads.add(this.holder(cache, pos).getFullChunkFuture().thenApply(result ->
                result.orElseThrow(() -> new IllegalStateException("Could not load " + pos + ": " + result.getError()))));
        }
        return CompletableFuture.allOf(loads.toArray(CompletableFuture[]::new)).thenApply(ignored -> loads.getFirst().resultNow());
    }

    private <T> CompletableFuture<T> run(Supplier<CompletableFuture<LevelChunk>> start, BiFunction<LevelChunk, Throwable, T> callback) {
        var future = CompletableFuture.supplyAsync(start, this.main).thenCompose(load -> load);
        // Expose a copy: cancelling a plugin future must not cancel ticket cleanup.
        return future.handleAsync((chunk, failure) -> {
            try {
                return callback.apply(chunk, failure);
            } finally {
                for (var holder : this.boosted) {
                    ((ChunkHolderBridge) holder).bridge$setAsyncLoadUrgent(false);
                }
                var manager = this.manager();
                if (this.probe != null) {
                    manager.bridge$removeTicketAtLevel(CHUNK_LOAD, this.probe, EMPTY, this);
                }
                for (var pos : this.tickets) {
                    manager.bridge$addTicketAtLevel(TicketType.UNKNOWN, pos, FULL, null);
                    manager.bridge$removeTicketAtLevel(CHUNK_LOAD, pos, FULL, this);
                }
            }
        }, this.main).copy();
    }

    private static <T> T logFailure(Throwable failure) {
        ArclightServer.LOGGER.error("Failed to load chunks asynchronously", failure);
        return null;
    }
}
