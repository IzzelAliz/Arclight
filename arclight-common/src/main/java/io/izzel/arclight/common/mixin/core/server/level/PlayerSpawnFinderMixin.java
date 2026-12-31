package io.izzel.arclight.common.mixin.core.server.level;

import com.google.common.math.IntMath;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.PlayerSpawnFinder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameType;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(PlayerSpawnFinder.class)
public abstract class PlayerSpawnFinderMixin {

    @Shadow @Final private int radius;
    @Shadow @Final private int offset;
    @Shadow @Final private int coprime;

    @Unique
    private int arclight$candidateArea() {
        long side = 2L * this.radius + 1L;
        return (int) Math.min(Integer.MAX_VALUE, side * side);
    }

    // MC-302446: only the number of attempts is capped, not the offset or stride domain.
    @ModifyExpressionValue(method = "<init>", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
        target = "Lnet/minecraft/server/level/PlayerSpawnFinder;candidateCount:I"), require = 2, allow = 2)
    private int arclight$sampleWholeArea(int attempts) {
        return this.arclight$candidateArea();
    }

    @ModifyReturnValue(method = "getCoprime(I)I", at = @At("RETURN"))
    private static int arclight$coprimeStride(int stride, int area) {
        while (IntMath.gcd(stride, area) != 1) {
            ++stride;
        }
        return stride;
    }

    @ModifyVariable(method = "scheduleNext()V", at = @At("STORE"), ordinal = 1, require = 1, allow = 1)
    private int arclight$samplePosition(int value, @Local(ordinal = 0) int candidateIndex) {
        return (int) ((this.offset + (long) this.coprime * candidateIndex) % this.arclight$candidateArea());
    }

    @ModifyExpressionValue(method = "findSpawn(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;)Ljava/util/concurrent/CompletableFuture;",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/storage/WorldData;getGameType()Lnet/minecraft/world/level/GameType;"))
    private static GameType arclight$worldGameMode(GameType original, ServerLevel level, BlockPos spawnSuggestion) {
        return level.serverLevelData.getGameType();
    }
}
