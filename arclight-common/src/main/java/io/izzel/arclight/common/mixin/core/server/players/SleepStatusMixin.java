package io.izzel.arclight.common.mixin.core.server.players;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.SleepStatus;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.List;
import java.util.function.Predicate;

@Mixin(SleepStatus.class)
public abstract class SleepStatusMixin {

    @Shadow private int sleepingPlayers;

    @ModifyExpressionValue(method = "update", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;isSleeping()Z"))
    private boolean arclight$countIgnored(boolean sleeping, @Local ServerPlayer player, @Share("ignored") LocalIntRef ignored) {
        if (!sleeping && player.bridge$isFauxSleeping()) {
            ignored.set(ignored.get() + 1);
        }
        return sleeping;
    }

    @ModifyExpressionValue(method = "update", at = @At(value = "INVOKE", target = "Ljava/util/Iterator;hasNext()Z"))
    private boolean arclight$finishSleepCount(boolean hasNext, @Share("ignored") LocalIntRef ignored) {
        if (!hasNext && this.sleepingPlayers > 0) {
            this.sleepingPlayers += ignored.get();
        }
        return hasNext;
    }

    @ModifyArg(method = "areEnoughDeepSleeping", at = @At(value = "INVOKE", target = "Ljava/util/stream/Stream;filter(Ljava/util/function/Predicate;)Ljava/util/stream/Stream;"), index = 0)
    private Predicate<ServerPlayer> arclight$includeIgnored(Predicate<ServerPlayer> deepSleeping) {
        return player -> deepSleeping.test(player) || player.bridge$isFauxSleeping();
    }

    @ModifyReturnValue(method = "areEnoughDeepSleeping", at = @At("RETURN"))
    private boolean arclight$requireDeepSleeper(boolean enough, int percentage, List<ServerPlayer> players) {
        return players.stream().anyMatch(Player::isSleepingLongEnough) && enough;
    }
}
