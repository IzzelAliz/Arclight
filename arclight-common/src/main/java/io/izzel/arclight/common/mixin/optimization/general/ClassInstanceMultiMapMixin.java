package io.izzel.arclight.common.mixin.optimization.general;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.izzel.arclight.common.mod.compat.ModIds;
import io.izzel.arclight.common.mod.mixins.annotation.LoadIfMod;
import net.minecraft.util.ClassInstanceMultiMap;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Mixin(ClassInstanceMultiMap.class)
@LoadIfMod(modid = {ModIds.LITHIUM, ModIds.CANARY, ModIds.RADIUM, ModIds.RECRUITS}, condition = LoadIfMod.ModCondition.ABSENT)
public class ClassInstanceMultiMapMixin<T> {

    // @formatter:off
    @Shadow @Final private Class<T> baseClass;
    @Shadow @Final @Mutable private Map<Class<?>, List<T>> byClass;
    @Shadow @Final @Mutable private List<T> allInstances;
    // @formatter:on

    private static final ArrayList<?> EMPTY_LIST = new ArrayList<>();

    @WrapOperation(method = "<init>(Ljava/lang/Class;)V", at = @At(value = "NEW", remap = false, target = "()Ljava/util/HashMap;"), require = 1, allow = 1)
    private HashMap<Class<?>, List<T>> optimization$dropClass(Operation<HashMap<Class<?>, List<T>>> original) {
        return null;
    }

    @SuppressWarnings("unchecked")
    @WrapOperation(method = "<init>(Ljava/lang/Class;)V", at = @At(value = "NEW", remap = false, target = "()Ljava/util/ArrayList;"), require = 1, allow = 1)
    private ArrayList<T> optimization$dropList(Operation<ArrayList<T>> original) {
        return (ArrayList<T>) EMPTY_LIST;
    }

    @Redirect(method = "<init>", at = @At(value = "INVOKE", remap = false, target = "Ljava/util/Map;put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"))
    private Object optimization$dropPut(Map<?, ?> map, Object key, Object value) {
        return null;
    }

    /**
     * @author IzzelAliz
     * @reason
     */
    @Overwrite(remap = false)
    public boolean add(T p_add_1_) {
        if (byClass != null) {
            boolean flag = false;

            for (Map.Entry<Class<?>, List<T>> entry : this.byClass.entrySet()) {
                if (entry.getKey().isInstance(p_add_1_)) {
                    flag |= entry.getValue().add(p_add_1_);
                }
            }

            return flag;
        } else {
            byClass = new HashMap<>();
            allInstances = new ArrayList<>();
            allInstances.add(p_add_1_);
            byClass.put(baseClass, allInstances);
            return true;
        }
    }

    /**
     * @author IzzelAliz
     * @reason
     */
    @Overwrite(remap = false)
    public boolean remove(Object p_remove_1_) {
        if (byClass == null) return false;
        boolean flag = false;

        for (Map.Entry<Class<?>, List<T>> entry : this.byClass.entrySet()) {
            if (entry.getKey().isInstance(p_remove_1_)) {
                List<T> list = entry.getValue();
                flag |= list.remove(p_remove_1_);
            }
        }

        return flag;
    }

    /**
     * @author IzzelAliz
     * @reason
     */
    @Overwrite(remap = false)
    public boolean contains(Object p_contains_1_) {
        return byClass != null && this.find(p_contains_1_.getClass()).contains(p_contains_1_);
    }

    /**
     * @author IzzelAliz
     * @reason
     */
    @Overwrite
    public <S> Collection<S> find(Class<S> p_219790_1_) {
        if (p_219790_1_ == baseClass) {
            return (Collection<S>) Collections.unmodifiableCollection(allInstances);
        }
        if (byClass == null) {
            return Collections.emptyList();
        }
        Collection<T> collection = this.byClass.get(p_219790_1_);
        if (collection == null) {
            collection = this.createList(p_219790_1_);
        }
        return (Collection<S>) Collections.unmodifiableCollection(collection);
    }

    private <S> Collection<T> createList(Class<S> p_219790_1_) {
        if (!this.baseClass.isAssignableFrom(p_219790_1_)) {
            throw new IllegalArgumentException("Don't know how to search for " + p_219790_1_);
        } else {
            List<T> list = new ArrayList<>();
            for (T value : this.allInstances) {
                if (p_219790_1_.isInstance(value)) {
                    list.add(value);
                }
            }
            this.byClass.put(p_219790_1_, list);
            return list;
        }
    }
}
