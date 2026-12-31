package io.izzel.arclight.forge.mod;

import com.google.common.graph.Graph;
import com.google.common.graph.Graphs;
import cpw.mods.modlauncher.ClassTransformer;
import cpw.mods.modlauncher.TransformingClassLoader;
import io.izzel.arclight.api.Unsafe;
import io.izzel.arclight.common.mod.ArclightCommon;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLLoader;
import net.minecraftforge.network.ForgePayload;
import org.objectweb.asm.ClassReader;

import java.lang.invoke.MethodHandle;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Set;

public class ForgeCommonImpl implements ArclightCommon.Api {

    private static final MethodHandle MH_TRANSFORM;

    static {
        try {
            ClassLoader classLoader = ForgeCommonImpl.class.getClassLoader();
            Field classTransformer = TransformingClassLoader.class.getDeclaredField("classTransformer");
            classTransformer.setAccessible(true);
            ClassTransformer tranformer = (ClassTransformer) classTransformer.get(classLoader);
            Method transform = tranformer.getClass().getDeclaredMethod("transform", byte[].class, String.class, String.class);
            MH_TRANSFORM = Unsafe.lookup().unreflect(transform).bindTo(tranformer);
        } catch (Throwable t) {
            throw new IllegalStateException("Unknown modlauncher version", t);
        }
    }

    @Override
    public byte[] platformRemapClass(byte[] cl) {
        String className = new ClassReader(cl).getClassName();
        try {
            return (byte[]) MH_TRANSFORM.invokeExact(cl, className.replace('/', '.'), "source");
        } catch (Throwable e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public CustomPacketPayload registerChannelsPayload(byte[] payload) {
        return ForgePayload.create(Identifier.withDefaultNamespace("register"), buf -> buf.writeBytes(payload));
    }

    @Override
    public boolean isModLoaded(String modid) {
        return net.minecraftforge.fml.loading.LoadingModList.getModFileById(modid) != null;
    }

    @Override
    public <T> Set<T> guavaReachableNodes(Graph<T> graph, T node) {
        return Graphs.reachableNodes(graph, node);
    }
}
