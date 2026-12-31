package io.izzel.arclight.common.mixin.core.server;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.izzel.arclight.common.bridge.core.server.ServerTickRateManagerBridge;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerTickRateManager;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Supplier;

@Mixin(ServerTickRateManager.class)
public abstract class ServerTickRateManagerMixin implements ServerTickRateManagerBridge {

    // @formatter:off
    @Shadow public abstract boolean isSprinting();
    @Shadow public abstract boolean requestGameToSprint(int time);
    @Shadow public abstract boolean stopSprinting(CommandSourceStack source);
    // @formatter:on

    private boolean arclight$sendLog = true;
    private boolean silent; // Paper added

    @Override
    public boolean bridge$requestGameToSprint(int time, boolean silent) {
        boolean sprinting = this.isSprinting();
        boolean interrupted = this.requestGameToSprint(time);
        if (!sprinting) {
            this.silent = silent;
        }
        return interrupted;
    }

    @WrapMethod(method = "requestGameToSprint(I)Z")
    private boolean arclight$requestSprint(int time, Operation<Boolean> original) {
        boolean sprinting = this.isSprinting();
        boolean silent = this.silent;
        boolean interrupted = original.call(time);
        // Keep any old-session report in the native request on its original flag.
        // A direct one-argument request starts a non-silent session by default.
        this.silent = sprinting && silent;
        return interrupted;
    }

    @Inject(method = "finishTickSprint(Lnet/minecraft/commands/CommandSourceStack;)V", at = @At(value = "FIELD",
        target = "Lnet/minecraft/server/ServerTickRateManager;remainingSprintTicks:J", opcode = Opcodes.PUTFIELD), require = 1, allow = 1)
    private void arclight$finishSprint(CallbackInfo ci) {
        this.silent = false;
    }

    public boolean stopSprinting(boolean sendLog) {
        try {
            arclight$sendLog = sendLog;
            return this.stopSprinting(null);
        } finally {
            arclight$sendLog = true;
        }
    }

    @WrapWithCondition(method = "finishTickSprint", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/commands/CommandSourceStack;sendSuccess(Ljava/util/function/Supplier;Z)V"), require = 1)
    private boolean arclight$send(CommandSourceStack source, Supplier<Component> supplier, boolean flag) {
        return this.arclight$sendLog && !this.silent;
    }

    @WrapWithCondition(method = "finishTickSprint", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/commands/CommandSourceStack;sendSuccessAsServer(Lnet/minecraft/server/MinecraftServer;Ljava/util/function/Supplier;Z)V"), require = 1)
    private boolean arclight$sendAsServer(MinecraftServer server, Supplier<Component> supplier, boolean flag) {
        return this.arclight$sendLog && !this.silent;
    }

    public boolean requestGameToSprint(int time, boolean silent) {
        return this.bridge$requestGameToSprint(time, silent);
    }

}
