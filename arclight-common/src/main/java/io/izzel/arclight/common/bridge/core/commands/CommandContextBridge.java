package io.izzel.arclight.common.bridge.core.commands;

import io.izzel.arclight.common.mod.command.CommandPermissionSet;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.ParseContext;
import net.minecraft.commands.ServerPlayerSuggestionContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.server.permissions.PermissionSetSupplier;
import net.minecraft.server.permissions.Permissions;
import org.jspecify.annotations.Nullable;

public interface CommandContextBridge {
    @Nullable CommandSourceStack legacyCommandSourceStack();

    static @Nullable CommandSourceStack source(PermissionSetSupplier context) {
        if (context instanceof CommandSourceStack stack) return stack;
        if (context instanceof CommandContextBridge bridge) return bridge.legacyCommandSourceStack();
        if (context instanceof ServerPlayerSuggestionContext player && player.entity() instanceof ServerPlayer sender) {
            return sender.createCommandSourceStack();
        }
        return null;
    }

    static PermissionSet selectorPermissions(PermissionSet permissions, PermissionSetSupplier context) {
        if (!(context instanceof ParseContext)) return permissions;
        if (context instanceof CommandSourceStack stack && ((CommandSourceStackBridge) stack).bridge$isBypassSelectorPermissions()) {
            return Permissions.COMMANDS_ENTITY_SELECTORS::equals;
        }
        if (!(permissions instanceof CommandPermissionSet)) {
            var stack = source(context);
            if (stack != null && stack.permissions() instanceof CommandPermissionSet view) {
                permissions = view;
            }
        }
        if (permissions instanceof CommandPermissionSet view) {
            return permission -> view.hasPermission(permission, "minecraft.command.selector");
        }
        return permissions;
    }

    record LegacyRequirement(java.util.function.Predicate<CommandSourceStack> predicate) implements java.util.function.Predicate<PermissionSetSupplier> {
        @Override
        public boolean test(PermissionSetSupplier supplier) {
            var stack = source(supplier);
            return stack != null && this.predicate.test(stack);
        }
    }

    interface Mutable extends CommandContextBridge {
        void bridge$setCommandSource(CommandSourceStack stack);
    }
}
