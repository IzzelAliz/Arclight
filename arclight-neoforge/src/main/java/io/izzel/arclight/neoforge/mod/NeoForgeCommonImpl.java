package io.izzel.arclight.neoforge.mod;

import com.google.common.graph.Graph;
import com.google.common.graph.Graphs;
import io.izzel.arclight.api.Unsafe;
import io.izzel.arclight.common.mod.ArclightCommon;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.payload.MinecraftRegisterPayload;
import org.objectweb.asm.ClassReader;

import java.lang.invoke.MethodHandle;
import java.lang.reflect.Method;
import java.util.Set;

public class NeoForgeCommonImpl implements ArclightCommon.Api {

    private static final MethodHandle MH_TRANSFORM;

    static {
        try {
            ClassLoader classLoader = NeoForgeCommonImpl.class.getClassLoader();
            Class<?> transformingClassLoader = Class.forName("net.neoforged.fml.classloading.transformation.TransformingClassLoader");
            // Use the loader entrypoint so frame recomputation retains its hierarchy context.
            Method transform = transformingClassLoader.getDeclaredMethod("maybeTransformClassBytes", byte[].class, String.class, String.class);
            MH_TRANSFORM = Unsafe.lookup().unreflect(transform).bindTo(classLoader);
        } catch (Throwable t) {
            throw new IllegalStateException("Unsupported FML transforming classloader", t);
        }
    }

    @Override
    public byte[] platformRemapClass(byte[] cl) {
        String className = new ClassReader(cl).getClassName();
        try {
            return (byte[]) MH_TRANSFORM.invokeExact(cl, className.replace('/', '.'), (String) null);
        } catch (Throwable e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public CustomPacketPayload registerChannelsPayload(byte[] payload) {
        var buf = new FriendlyByteBuf(Unpooled.wrappedBuffer(payload));
        try {
            return MinecraftRegisterPayload.STREAM_CODEC.decode(buf);
        } finally {
            buf.release();
        }
    }

    @Override
    public boolean isModLoaded(String modid) {
        var loader = net.neoforged.fml.loading.FMLLoader.getCurrent();
        return loader.getLoadingModList().getModFileById(modid) != null;
    }

    @Override
    public <T> Set<T> guavaReachableNodes(Graph<T> graph, T node) {
        return Graphs.reachableNodes(graph, node);
    }
}
