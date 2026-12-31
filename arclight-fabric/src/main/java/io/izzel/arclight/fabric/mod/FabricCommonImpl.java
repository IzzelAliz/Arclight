package io.izzel.arclight.fabric.mod;

import com.google.common.graph.Graph;
import com.google.common.graph.Graphs;
import io.izzel.arclight.common.mod.ArclightCommon;
import io.netty.buffer.Unpooled;
import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.impl.networking.RegistrationPayload;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.impl.transformer.FabricTransformer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.objectweb.asm.ClassReader;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.transformer.IMixinTransformer;

import java.util.Set;

public class FabricCommonImpl implements ArclightCommon.Api {

    @Override
    public byte[] platformRemapClass(byte[] cl) {
        var name = new ClassReader(cl).getClassName();
        var bytes = FabricTransformer.transform(false, EnvType.SERVER, name.replace('/', '.'), cl);
        bytes = ((IMixinTransformer) MixinEnvironment.getCurrentEnvironment().getActiveTransformer()).transformClassBytes(name, name, bytes);
        return bytes;
    }

    @Override
    public CustomPacketPayload registerChannelsPayload(byte[] payload) {
        var buf = new FriendlyByteBuf(Unpooled.wrappedBuffer(payload));
        try {
            return RegistrationPayload.REGISTER_CODEC.decode(buf);
        } finally {
            buf.release();
        }
    }

    @Override
    public boolean isModLoaded(String modid) {
        return FabricLoader.getInstance().isModLoaded(modid);
    }

    @Override
    public <T> Set<T> guavaReachableNodes(Graph<T> graph, T node) {
        return Graphs.reachableNodes(graph, node);
    }
}