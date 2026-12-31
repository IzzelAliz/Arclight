package io.izzel.arclight.common.mixin.core.network.protocol.handshake;

import net.minecraft.network.protocol.handshake.ClientIntentionPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(ClientIntentionPacket.class)
public class ClientIntentionPacketMixin {

    @ModifyArg(method = "<clinit>", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/network/codec/ByteBufCodecs;stringUtf8(I)Lnet/minecraft/network/codec/StreamCodec;"), index = 0, require = 1, allow = 1)
    private static int arclight$bungeeHostname(int maxLength) {
        return Short.MAX_VALUE;
    }
}
