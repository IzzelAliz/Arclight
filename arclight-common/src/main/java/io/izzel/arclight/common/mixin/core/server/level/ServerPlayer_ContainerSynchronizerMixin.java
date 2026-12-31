package io.izzel.arclight.common.mixin.core.server.level;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.TypedDataComponent;
import net.minecraft.network.HashedPatchMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.Set;

@Mixin(targets = "net.minecraft.server.level.ServerPlayer$1")
public abstract class ServerPlayer_ContainerSynchronizerMixin {

    @Unique private static final Set<DataComponentType<?>> arclight$largeComponents = Set.of(
        DataComponents.CONTAINER, DataComponents.BUNDLE_CONTENTS, DataComponents.CHARGED_PROJECTILES,
        DataComponents.WRITABLE_BOOK_CONTENT, DataComponents.WRITTEN_BOOK_CONTENT,
        DataComponents.BLOCK_ENTITY_DATA, DataComponents.ENTITY_DATA, DataComponents.CUSTOM_DATA);
    @Unique private LoadingCache<TypedDataComponent<?>, Integer> arclight$largeCache;

    @ModifyArg(method = "createSlot", index = 0, require = 1, allow = 1,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/RemoteSlot$Synchronized;<init>(Lnet/minecraft/network/HashedPatchMap$HashGenerator;)V"))
    private HashedPatchMap.HashGenerator arclight$cacheLargeComponents(HashedPatchMap.HashGenerator original) {
        if (this.arclight$largeCache == null) {
            this.arclight$largeCache = CacheBuilder.newBuilder().maximumSize(256L).build(CacheLoader.from(original::apply));
        }
        return component -> arclight$largeComponents.contains(component.type())
            ? this.arclight$largeCache.getUnchecked(component) : original.apply(component);
    }
}
