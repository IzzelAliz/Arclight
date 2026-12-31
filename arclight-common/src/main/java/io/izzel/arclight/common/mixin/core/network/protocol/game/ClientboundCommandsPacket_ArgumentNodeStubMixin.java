package io.izzel.arclight.common.mixin.core.network.protocol.game;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.izzel.arclight.common.mod.util.VelocitySupport;
import io.papermc.paper.configuration.GlobalConfiguration;
import net.minecraft.commands.arguments.SerializableArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.VarInt;
import net.minecraft.network.codec.StreamCodec;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = {
    "net.minecraft.network.protocol.game.ClientboundCommandsPacket$ArgumentNodeStubWithSuggestion",
    "net.minecraft.network.protocol.game.ClientboundCommandsPacket$ArgumentNodeStubWithoutSuggestion"
})
public abstract class ClientboundCommandsPacket_ArgumentNodeStubMixin {

    private static final int ARCLIGHT_WRAP_INDEX = -256;

    @ModifyExpressionValue(method = "<clinit>", require = 1, allow = 1,
        at = @At(value = "FIELD", target = "Lnet/minecraft/commands/arguments/SerializableArgumentTypes;STREAM_CODEC:Lnet/minecraft/network/codec/StreamCodec;"))
    private static StreamCodec<RegistryFriendlyByteBuf, SerializableArgument<?>> arclight$wrapArgument(
            StreamCodec<RegistryFriendlyByteBuf, SerializableArgument<?>> codec) {
        return StreamCodec.of((buf, argument) -> {
            if (!GlobalConfiguration.get().proxies.bungeeCord.enabled && !VelocitySupport.isEnabled()) {
                codec.encode(buf, argument);
                return;
            }
            var key = BuiltInRegistries.COMMAND_ARGUMENT_TYPE.getKey(argument.type());
            if (key != null && (key.getNamespace().equals("minecraft") || key.getNamespace().equals("brigadier"))) {
                codec.encode(buf, argument);
                return;
            }

            // Encode once on the real connection buffer, including its negotiated registry ids.
            int start = buf.writerIndex();
            codec.encode(buf, argument);
            var encoded = buf.slice(start, buf.writerIndex() - start);
            int id = VarInt.read(encoded);
            byte[] payload = new byte[encoded.readableBytes()];
            encoded.readBytes(payload);
            buf.writerIndex(start);
            buf.writeVarInt(ARCLIGHT_WRAP_INDEX);
            buf.writeVarInt(id);
            buf.writeVarInt(payload.length);
            buf.writeBytes(payload);
        }, codec::decode);
    }
}
