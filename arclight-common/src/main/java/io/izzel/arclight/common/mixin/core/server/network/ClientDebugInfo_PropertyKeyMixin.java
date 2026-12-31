package io.izzel.arclight.common.mixin.core.server.network;

import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(targets = "net.minecraft.server.network.ClientDebugInfo$PropertyKey")
public abstract class ClientDebugInfo_PropertyKeyMixin implements Comparable<ClientDebugInfo_PropertyKeyMixin> {

    @Shadow @Final private Identifier mod;
    @Shadow @Final private Identifier property;

    @Override
    public int compareTo(ClientDebugInfo_PropertyKeyMixin other) {
        int result = this.mod.compareTo(other.mod);
        return result != 0 ? result : this.property.compareTo(other.property);
    }
}
