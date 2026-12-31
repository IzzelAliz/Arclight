package io.izzel.arclight.common.bridge.core.network;

import io.papermc.paper.connection.DisconnectionReason;
import org.jspecify.annotations.Nullable;

public interface DisconnectionDetailsBridge {
    void bridge$setDisconnectionReason(DisconnectionReason reason);

    @Nullable DisconnectionReason bridge$getDisconnectionReason();
}
