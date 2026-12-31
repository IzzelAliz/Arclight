package io.izzel.arclight.common.mixin.core.server.commands;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.brigadier.context.CommandContext;
import io.izzel.arclight.common.bridge.core.world.clock.ServerClockOwnerBridge;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.core.Holder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.commands.TimeCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.clock.ServerClockManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Paper command events before actual clock writes; native query/pause/rate paths remain intact. */
@Mixin(TimeCommand.class)
public class TimeCommandMixin {

    @org.spongepowered.asm.mixin.Shadow @org.spongepowered.asm.mixin.Final
    private static com.mojang.brigadier.exceptions.Dynamic2CommandExceptionType ERROR_ALREADY_AT_TIME;

    @org.spongepowered.asm.mixin.injection.Inject(method = "setTotalTicks", at = @At("HEAD"), cancellable = true)
    private static void arclight$setTime(CommandSourceStack source, Holder<WorldClock> clock, int ticks,
            org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Integer> cir) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerClockManager manager = source.getLevel().clockManager();
        long current = manager.getInstance(clock).totalTicks();
        var event = org.bukkit.craftbukkit.event.CraftEventFactory.createTimeSkipEvent(source, clock, ticks - current);
        boolean allowed = event.callEvent();
        final long result = allowed ? Math.max(current + event.getSkipAmount(), 0L) : ticks;
        if (result == current) {
            throw ERROR_ALREADY_AT_TIME.create(clock.getRegisteredName(), result);
        }
        if (allowed) {
            manager.setTotalTicks(clock, result);
        }
        source.sendSuccess(() -> net.minecraft.network.chat.Component.translatable(
            "commands.time.set.absolute", clock.getRegisteredName(), result), true);
        cir.setReturnValue(wrapTime(result));
    }

    @org.spongepowered.asm.mixin.Shadow
    private static int wrapTime(long ticks) {
        throw new AssertionError();
    }

    @WrapOperation(method = "addTime", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/clock/ServerClockManager;addTicks(Lnet/minecraft/core/Holder;I)V"), require = 1)
    private static void arclight$commandAdd(ServerClockManager manager, Holder<WorldClock> clock,
            int ticks, Operation<Void> original, CommandSourceStack source) {
        var event = org.bukkit.craftbukkit.event.CraftEventFactory.createTimeSkipEvent(source, clock, ticks);
        if (event.callEvent()) {
            ((ServerClockOwnerBridge) manager).bridge$addTicks(clock, event.getSkipAmount());
        }
    }

    @WrapOperation(method = "setTimeToTimeMarker", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/clock/ServerClockManager;moveToTimeMarker(Lnet/minecraft/core/Holder;Lnet/minecraft/resources/ResourceKey;)Lnet/minecraft/world/clock/ServerClockManager$MoveResult;"), require = 1)
    private static ServerClockManager.MoveResult arclight$commandMarker(ServerClockManager manager, Holder<WorldClock> clock,
            net.minecraft.resources.ResourceKey<net.minecraft.world.clock.ClockTimeMarker> marker,
            Operation<ServerClockManager.MoveResult> original, CommandSourceStack source) {
        var target = ((ServerClockOwnerBridge) manager).bridge$timeMarker(clock, marker);
        if (target.isEmpty()) {
            return ServerClockManager.MoveResult.NO_TIME_MARKER_FOUND;
        }
        long current = manager.getInstance(clock).totalTicks();
        var event = org.bukkit.craftbukkit.event.CraftEventFactory.createTimeSkipEvent(source, clock, target.getAsLong() - current);
        if (!event.callEvent() || event.getSkipAmount() == 0) {
            return ServerClockManager.MoveResult.NOT_MOVED;
        }
        manager.setTotalTicks(clock, current + event.getSkipAmount());
        return ServerClockManager.MoveResult.MOVED;
    }

    @Redirect(method = {
        "queryTime", "queryTimelineTicks", "queryTimelineRepetitions",
        "setTotalTicks", "addTime", "setTimeToTimeMarker", "setPaused", "setRate"
    }, at = @At(value = "INVOKE", target = "Lnet/minecraft/server/MinecraftServer;clockManager()Lnet/minecraft/world/clock/ServerClockManager;"), require = 8)
    private static ServerClockManager arclight$sourceWorldClock(MinecraftServer server, CommandSourceStack source) {
        return source.getLevel().clockManager();
    }

    @Redirect(method = "lambda$suggestTimeMarker$0",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/server/MinecraftServer;clockManager()Lnet/minecraft/world/clock/ServerClockManager;"), require = 1)
    private static ServerClockManager arclight$markerWorldClock(MinecraftServer server,
            @Local(argsOnly = true) CommandContext<? extends SuggestionContext> context) {
        return ((ServerLevel) context.getSource().level()).clockManager();
    }
}
