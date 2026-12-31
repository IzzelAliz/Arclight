package io.izzel.arclight.common.mixin.core.network;

import io.izzel.arclight.common.bridge.core.network.DisconnectionDetailsBridge;
import io.papermc.paper.connection.DisconnectionReason;
import net.minecraft.network.DisconnectionDetails;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(DisconnectionDetails.class)
public abstract class DisconnectionDetailsMixin implements DisconnectionDetailsBridge {
    @Unique private @Nullable DisconnectionReason arclight$disconnectionReason;

    @Override
    public void bridge$setDisconnectionReason(DisconnectionReason reason) {
        this.arclight$disconnectionReason = reason;
    }

    @Override
    public @Nullable DisconnectionReason bridge$getDisconnectionReason() {
        return this.arclight$disconnectionReason;
    }
}
