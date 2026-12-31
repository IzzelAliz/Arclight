package io.izzel.arclight.common.mixin.core.server.network;

import io.izzel.arclight.mixin.Decorate;
import io.izzel.arclight.mixin.DecorationOps;
import net.minecraft.server.network.ClientDebugInfo;
import org.jspecify.annotations.Nullable;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

@Mixin(ClientDebugInfo.class)
public abstract class ClientDebugInfoMixin {

    @Shadow private @Nullable String brand;

    public @Nullable String getBrand() {
        return this.brand;
    }

    @ModifyConstant(method = "lambda$appendModInfo$1", constant = @Constant(intValue = 262144), require = 1, allow = 1)
    private int arclight$propertyLimit(int original) {
        return 16384;
    }

    // HashMap checks the generic Comparable<Self> signature, which Mixin need not retain.
    // Use the key's natural order directly for the private property index.
    @Decorate(method = "appendModInfo", at = @At(value = "FIELD", opcode = Opcodes.PUTFIELD,
        target = "Lnet/minecraft/server/network/ClientDebugInfo;modProperties:Ljava/util/Map;"), require = 1, allow = 1)
    private void arclight$indexProperties(ClientDebugInfo info, Map<?, ?> properties) throws Throwable {
        if (properties.getClass() == HashMap.class && properties.isEmpty()) {
            properties = new TreeMap<>();
        }
        DecorationOps.callsite().invoke(info, properties);
    }
}
