package io.izzel.arclight.common.bridge.core.commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.tree.CommandNode;
import io.papermc.paper.configuration.GlobalConfiguration;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.ServerPlayerSuggestionContext;
import net.minecraft.commands.arguments.DimensionArgument;
import net.minecraft.commands.arguments.SerializableArgument;
import net.minecraft.commands.suggestions.ServerOnlyCustomSuggestion;
import net.minecraft.server.permissions.PermissionSetSupplier;

import java.util.Map;
import java.util.function.Function;

public interface CommandsBridge {
    final class BukkitResult extends net.minecraft.commands.ParseBox.Result {
        public BukkitResult(net.minecraft.commands.ParseBox.Result result) {
            super(result.commandString(), result.parseResults);
        }
    }

    static boolean showNode(CommandNode<?> node, Object source) {
        return !(source instanceof CommandSourceStack || source instanceof ServerPlayerSuggestionContext)
            || GlobalConfiguration.get().commands.sendNamespacedCommands || !node.getName().contains(":");
    }

    static ArgumentBuilder<?, ?> prepareSuggestions(ArgumentBuilder<?, ?> builder, Object source) {
        if ((source instanceof CommandSourceStack || source instanceof ServerPlayerSuggestionContext)
            && builder instanceof RequiredArgumentBuilder<?, ?> argument && argument.getSuggestionsProvider() == null
            && argument.getType() instanceof SerializableArgument.BrigadierWrapper<?> wrapper
            && wrapper.argument().type().equals(DimensionArgument.TYPE)
            && GlobalConfiguration.get().commands.serverSideDimensionSuggestions) {
            ServerOnlyCustomSuggestion suggestions = (server, context, input) -> wrapper.listSuggestions(context, input);
            argument.suggests(suggestions.toBrigadier());
        }
        return builder;
    }

    interface RestrictedMarker {
        boolean restricted();
    }

    default com.mojang.brigadier.tree.RootCommandNode<net.minecraft.commands.CommandSourceStack> bridge$forge$filterCommandTree(
            net.minecraft.server.level.ServerPlayer player,
            com.mojang.brigadier.tree.RootCommandNode<net.minecraft.commands.CommandSourceStack> root) {
        return root;
    }

    default <S extends PermissionSetSupplier, T extends PermissionSetSupplier> void bridge$forge$mergeNode(CommandNode<S> sourceNode, CommandNode<T> resultNode,
                                       Map<CommandNode<S>, CommandNode<T>> sourceToResult,
                                       S canUse, Command<T> execute,
                                       Function<SuggestionProvider<S>, SuggestionProvider<T>> sourceToResultSuggestion) {
    }
}
