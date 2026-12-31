package io.izzel.arclight.common.mixin.core.network;

import io.izzel.arclight.common.mod.inventory.InventoryPacketTooLargeException;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import net.minecraft.network.PacketEncoder;
import net.minecraft.network.protocol.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PacketEncoder.class)
public abstract class PacketEncoderMixin {

    @Inject(method = "encode(Lio/netty/channel/ChannelHandlerContext;Lnet/minecraft/network/protocol/Packet;Lio/netty/buffer/ByteBuf;)V", require = 2, allow = 2,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/network/ProtocolSwapHandler;handleOutboundTerminalPacket(Lio/netty/channel/ChannelHandlerContext;Lnet/minecraft/network/protocol/Packet;)V"))
    private void arclight$checkInventoryPacket(ChannelHandlerContext ctx, Packet<?> packet, ByteBuf output, CallbackInfo ci) {
        InventoryPacketTooLargeException.check(packet, output.readableBytes());
    }
}
