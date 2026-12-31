package io.izzel.arclight.fabric.mixin.compat.permission;

import io.izzel.arclight.common.mod.mixins.annotation.LoadIfMod;
import net.fabricmc.fabric.impl.permission.FabricPermissionCommandCheck;
import net.minecraft.commands.CommandBox;
import net.minecraft.server.permissions.PermissionSetSupplier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Predicate;

@LoadIfMod(modid = "fabric-permission-api-v1", condition = LoadIfMod.ModCondition.PRESENT)
@Mixin(CommandBox.class)
public abstract class CommandBoxMixin_Fabric {

    @Inject(method = "convertNodePermissionCheck(Ljava/util/function/Predicate;)Ljava/util/function/Predicate;",
        at = @At("HEAD"), cancellable = true, require = 1, allow = 1)
    private static void arclight$keepFabricRequirement(Predicate<? extends PermissionSetSupplier> original,
                                                       CallbackInfoReturnable<Predicate<?>> cir) {
        if (original instanceof FabricPermissionCommandCheck<?> check) {
            cir.setReturnValue(check.cast());
        }
    }
}
