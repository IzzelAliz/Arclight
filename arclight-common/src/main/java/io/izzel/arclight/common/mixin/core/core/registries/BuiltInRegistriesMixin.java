package io.izzel.arclight.common.mixin.core.core.registries;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import io.izzel.arclight.common.mod.server.PaperRegistryHooks;
import io.papermc.paper.registry.PaperRegistryAccess;
import io.papermc.paper.registry.PaperRegistryListenerManager;
import net.minecraft.core.Registry;
import net.minecraft.core.WritableRegistry;
import net.minecraft.core.registries.BuiltinRegistryBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BuiltinRegistryBuilder.class)
public class BuiltInRegistriesMixin {

    @Shadow @Final private WritableRegistry<WritableRegistry<?>> registry;

    @Unique
    private boolean arclight$isBuiltinRoot() {
        return Registries.ROOT_REGISTRY_NAME.equals(this.registry.key().identifier());
    }

    // Forge has replaced the registry argument by this point. NeoForge's second add records order only.
    @ModifyArg(method = "internalRegister(Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/core/WritableRegistry;Lnet/minecraft/core/registries/BuiltinRegistryBuilder$RegistryBootstrap;)Lnet/minecraft/core/WritableRegistry;",
        at = @At(value = "INVOKE", target = "Ljava/util/List;add(Ljava/lang/Object;)Z", ordinal = 0, remap = false),
        index = 0, require = 1, expect = 1, allow = 1)
    private <T> Object arclight$registerApiRegistry(Object task, @Local(argsOnly = true) ResourceKey<? extends Registry<T>> name,
                                                   @Local(argsOnly = true) WritableRegistry<T> child) {
        if (!this.arclight$isBuiltinRoot()) return task;
        PaperRegistryAccess.instance().registerRegistry(child);
        return (Runnable) () -> {
            ((Runnable) task).run();
            PaperRegistryAccess.instance().lockReferenceHolders(name);
        };
    }

    @Inject(method = "createContents()V", at = @At("HEAD"), require = 1, expect = 1, allow = 1)
    private void arclight$initializeApiRegistries(CallbackInfo ci) {
        if (!this.arclight$isBuiltinRoot()) return;
        this.registry.freeze();
        // Create the CraftRegistry wrappers before any loader can lock their reference holders.
        try {
            Class.forName(org.bukkit.Registry.class.getName());
        } catch (ClassNotFoundException ex) {
            throw new RuntimeException(ex);
        }
    }

    @WrapOperation(method = "freeze()V", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/Registry;freeze()Lnet/minecraft/core/Registry;"),
        require = 1, expect = 1, allow = 1)
    private Registry<?> arclight$compose(Registry<?> child, Operation<Registry<?>> original) {
        if (this.arclight$isBuiltinRoot()) {
            PaperRegistryListenerManager.INSTANCE.runFreezeListeners(child.key(), PaperRegistryHooks.staticConversions());
        }
        return original.call(child);
    }
}
