package io.izzel.arclight.common.mixin.bukkit;

import io.izzel.arclight.common.bridge.core.server.level.ServerLevelBridge;
import io.izzel.arclight.common.bridge.core.world.level.saveddata.WeatherDataBridge;
import io.izzel.arclight.mixin.Decorate;
import io.izzel.arclight.mixin.DecorationOps;
import io.izzel.arclight.common.mod.server.world.AsyncChunkLoader;
import io.izzel.arclight.common.mod.server.world.BukkitWorldIdentity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.WeatherData;
import org.bukkit.Chunk;
import org.bukkit.craftbukkit.CraftWorld;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.nio.file.Path;
import java.util.function.Consumer;

@Mixin(CraftWorld.class)
public abstract class CraftWorldMixin {

    @Decorate(method = "setStorm(Z)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/saveddata/WeatherData;setRaining(Z)V"), remap = false)
    private void arclight$stormScope(WeatherData weather, boolean value) throws Throwable {
        var weatherBridge = (WeatherDataBridge) (Object) weather;
        var previous = weatherBridge.bridge$swapWeatherCause(com.mojang.datafixers.util.Pair.of(this.world, org.bukkit.event.weather.WeatherChangeEvent.Cause.PLUGIN));
        try {
            DecorationOps.callsite().invoke(weather, value);
        } finally {
            weatherBridge.bridge$swapWeatherCause(previous);
        }
    }

    @Decorate(method = "setThundering(Z)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/saveddata/WeatherData;setThundering(Z)V"), remap = false)
    private void arclight$thunderScope(WeatherData weather, boolean value) throws Throwable {
        var weatherBridge = (WeatherDataBridge) (Object) weather;
        var previous = weatherBridge.bridge$swapWeatherCause(com.mojang.datafixers.util.Pair.of(this.world, org.bukkit.event.weather.WeatherChangeEvent.Cause.PLUGIN));
        try {
            DecorationOps.callsite().invoke(weather, value);
        } finally {
            weatherBridge.bridge$swapWeatherCause(previous);
        }
    }

    // @formatter:off
    @Shadow @Final private ServerLevel world;
    // @formatter:on

    @Inject(method = "getChunkAtAsync(IIZZLjava/util/function/Consumer;)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void arclight$loadChunk(int x, int z, boolean gen, boolean urgent, Consumer<? super Chunk> callback, CallbackInfo ci) {
        AsyncChunkLoader.load(this.world, x, z, gen, urgent, callback);
        ci.cancel();
    }

    @Inject(method = "getChunksAtAsync(IIIIZLjava/lang/Runnable;)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void arclight$loadChunks(int minX, int minZ, int maxX, int maxZ, boolean urgent, Runnable callback, CallbackInfo ci) {
        AsyncChunkLoader.loadArea(this.world, minX, minZ, maxX, maxZ, urgent, callback);
        ci.cancel();
    }

    /**
     * @author IzzelAliz
     * @reason Resolve both Path and the World#getWorldFolder default through the
     * per-world storage bridge, preserving Bukkit identity for mod dimensions.
     */
    @Overwrite(remap = false)
    public Path getWorldPath() {
        return BukkitWorldIdentity.getWorldFolder(((ServerLevelBridge) this.world).bridge$getConvertable(), this.world.dimension());
    }
}
