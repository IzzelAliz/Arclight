package io.izzel.arclight.common.mixin.core.server.level;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.izzel.arclight.common.bridge.core.server.level.TicketTypeBridge;
import io.izzel.arclight.common.mod.mixins.annotation.TransformAccess;
import net.minecraft.server.level.TicketType;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(TicketType.class)
public abstract class TicketTypeMixin implements TicketTypeBridge {

    @TransformAccess(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC)
    private static long pluginTimeout = 0L;
    @TransformAccess(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC | Opcodes.ACC_FINAL)
    private static final TicketType PLUGIN = arclight$register("plugin", TicketType.NO_TIMEOUT, TicketType.FLAG_LOADING | TicketType.FLAG_SIMULATION | TicketType.FLAG_KEEP_DIMENSION_ACTIVE);
    @TransformAccess(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC | Opcodes.ACC_FINAL)
    private static final TicketType PLUGIN_TICKET = arclight$register("plugin_ticket", TicketType.NO_TIMEOUT, TicketType.FLAG_LOADING | TicketType.FLAG_SIMULATION | TicketType.FLAG_KEEP_DIMENSION_ACTIVE);

    @TransformAccess(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC | Opcodes.ACC_FINAL)
    private static final TicketType CHUNK_LOAD = arclight$register("chunk_load", TicketType.NO_TIMEOUT, TicketType.FLAG_LOADING);
    @TransformAccess(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC | Opcodes.ACC_FINAL)
    private static final TicketType POST_TELEPORT = arclight$register("post_teleport", 5L, TicketType.FLAG_LOADING | TicketType.FLAG_SIMULATION);

    @Invoker("register")
    private static TicketType arclight$register(String name, long timeout, int flags) {
        throw new AssertionError();
    }

    /**
     * @author IzzelAliz
     * @reason Paper exposes the configured plugin-loaded chunk timeout through TicketType.PLUGIN.
     */
    @Overwrite
    public long timeout() {
        return (Object) this == PLUGIN ? pluginTimeout : this.arclight$timeout();
    }

    @ModifyExpressionValue(method = "hasTimeout()Z", require = 1, allow = 1,
        at = @At(value = "FIELD", target = "Lnet/minecraft/server/level/TicketType;timeout:J"))
    private long arclight$effectiveTimeout(long original) {
        return (Object) this == PLUGIN ? this.timeout() : original;
    }

    @Override
    public void bridge$setPluginTimeout(long timeout) {
        pluginTimeout = timeout;
    }

    @Accessor("timeout")
    public abstract long arclight$timeout();

    @Override @Accessor(value = "timeout")
    public abstract void bridge$setLifespan(long lifespan);
}
