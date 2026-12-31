package io.izzel.arclight.common.mixin.core.world.level.chunk;

import io.izzel.arclight.common.bridge.core.world.level.chunk.ProtoChunkBridge;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.RetroGen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;

@Mixin(ProtoChunk.class)
public abstract class ProtoChunkMixin implements ProtoChunkBridge {

    @Unique private boolean arclight$upgradedFullChunk;

    @Inject(method = "setRetroGen(Lnet/minecraft/world/level/levelgen/RetroGen;)V", at = @At("RETURN"), require = 1, allow = 1)
    private void arclight$markUpgradedFullChunk(@Nullable RetroGen retroGen, CallbackInfo ci) {
        if (retroGen != null && retroGen.targetStatus() == ChunkStatus.FULL) {
            this.arclight$upgradedFullChunk = true;
        }
    }

    @Override
    public boolean bridge$isUpgradedFullChunk() {
        return this.arclight$upgradedFullChunk;
    }
}
