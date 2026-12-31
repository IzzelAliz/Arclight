package io.izzel.arclight.common.mod.server;

import io.papermc.paper.registry.data.util.Conversions;
import io.izzel.arclight.common.mixin.core.server.RegistryLayerAccessor;

public final class PaperRegistryHooks {
    private PaperRegistryHooks() {}

    private static final class StaticConversions {
        private static final Conversions INSTANCE = new Conversions(RegistryLayerAccessor.arclight$staticAccess());
    }

    public static Conversions staticConversions() {
        return StaticConversions.INSTANCE;
    }
}
