package io.izzel.arclight.common.mixin.core.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.tree.CommandNode;
import io.izzel.arclight.common.bridge.core.commands.CommandContextBridge;
import io.papermc.paper.command.brigadier.BukkitPermissionPredicate;
import net.minecraft.server.permissions.PermissionSetSupplier;
import io.izzel.arclight.common.bridge.core.commands.CommandBoxBridge;
import io.izzel.arclight.common.bridge.core.commands.NodeConverterBridge;
import io.papermc.paper.command.brigadier.UpstreamRootNode;
import net.minecraft.commands.CommandBox;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.ParseContext;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Predicate;

@Mixin(CommandBox.class)
public abstract class CommandBoxMixin<T extends ParseContext> implements CommandBoxBridge<T> {

    @Shadow @Final protected CommandDispatcher<T> dispatcher;
    @Shadow @Final private static Predicate<?> DEFAULT_ARGUMENT_PREDICATE;

    // Only handle the fallback that would otherwise reject plugin predicates.
    @Inject(method = "convertNodePermissionCheck", cancellable = true, require = 1, allow = 1,
        at = @At(value = "NEW", target = "java/lang/UnsupportedOperationException"))
    @SuppressWarnings("unchecked")
    private static void arclight$convertRequirement(Predicate<? extends PermissionSetSupplier> original,
                                                  CallbackInfoReturnable<Predicate<?>> cir) {
        if (original instanceof BukkitPermissionPredicate<?> bukkit) {
            cir.setReturnValue(bukkit.cast());
        } else if (original instanceof CommandContextBridge.LegacyRequirement legacy) {
            cir.setReturnValue(legacy);
        } else {
            cir.setReturnValue(new CommandContextBridge.LegacyRequirement((Predicate<CommandSourceStack>) original));
        }
    }

    @Inject(method = "canNodeRun", cancellable = true, require = 1, allow = 1,
        at = @At(value = "NEW", target = "java/lang/UnsupportedOperationException"))
    private static void arclight$testRequirement(CommandNode<? extends PermissionSetSupplier> node,
                                                PermissionSetSupplier context, CallbackInfoReturnable<Boolean> cir) {
        var requirement = node.getRequirement();
        if (requirement == DEFAULT_ARGUMENT_PREDICATE) {
            cir.setReturnValue(true);
        } else if (requirement instanceof BukkitPermissionPredicate<?> bukkit) {
            cir.setReturnValue(bukkit.<PermissionSetSupplier>cast().test(context));
        } else if (requirement instanceof CommandContextBridge.LegacyRequirement legacy) {
            cir.setReturnValue(legacy.test(context));
        }
    }

    @Unique private NodeConverterBridge<CommandSourceStack, T> arclight$nodeConverter;

    @Override
    public void bridge$setNodeConverter(NodeConverterBridge<CommandSourceStack, T> converter) {
        this.arclight$nodeConverter = converter;
    }

    @Override
    public UpstreamRootNode.DownstreamRootNode<T> bridge$downstreamRoot() {
        return new UpstreamRootNode.DownstreamRootNode<>(this.dispatcher.getRoot(), this.arclight$nodeConverter);
    }
}
