package io.izzel.arclight.common.mod.util;

import io.izzel.arclight.api.Unsafe;

import java.lang.invoke.MethodType;

public class AdventureServices {

    /**
     * Adventure looks up its service providers with its own class loader. On Forge and NeoForge
     * that loader is a parent of the game layer, so it cannot see Paper's providers in our module.
     * Register them with Adventure's loader. Call once, before Adventure loads any service.
     */
    public static void register() {
        var module = AdventureServices.class.getModule();
        if (!module.isNamed()) {
            return;
        }
        try {
            var catalogType = Class.forName("jdk.internal.module.ServicesCatalog");
            var getCatalog = Unsafe.lookup().findStatic(catalogType, "getServicesCatalog", MethodType.methodType(catalogType, ClassLoader.class));
            var addProvider = Unsafe.lookup().findVirtual(catalogType, "addProvider", MethodType.methodType(void.class, Module.class, Class.class, Class.class));
            var loader = AdventureServices.class.getClassLoader();
            for (var provides : module.getDescriptor().provides()) {
                if (!provides.service().startsWith("net.kyori.adventure.")) {
                    continue;
                }
                var service = Class.forName(provides.service(), false, loader);
                if (service.getClassLoader() == loader) {
                    continue;
                }
                var catalog = getCatalog.invoke(service.getClassLoader());
                for (var provider : provides.providers()) {
                    addProvider.invoke(catalog, module, service, Class.forName(provider, false, loader));
                }
            }
        } catch (Throwable t) {
            throw new IllegalStateException("Cannot register Adventure service providers", t);
        }
    }
}
