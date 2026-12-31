package io.izzel.arclight.common.mixin.core.commands;

import com.google.common.collect.Maps;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.ContextChain;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.tree.CommandNode;
import net.minecraft.server.permissions.PermissionSetSupplier;
import com.mojang.brigadier.tree.RootCommandNode;
import io.izzel.arclight.common.bridge.core.commands.CommandBoxBridge;
import io.izzel.arclight.common.bridge.core.commands.CommandSourceStackBridge;
import io.izzel.arclight.common.bridge.core.commands.CommandsBridge;
import io.izzel.arclight.common.bridge.core.server.level.ServerPlayerBridge;
import io.izzel.arclight.common.mod.compat.CommandNodeHooks;
import io.izzel.arclight.common.mod.mixins.annotation.CreateConstructor;
import io.izzel.arclight.common.mod.mixins.annotation.ShadowConstructor;
import io.izzel.arclight.common.mod.util.BukkitDispatcher;
import io.izzel.arclight.mixin.Decorate;
import io.izzel.arclight.mixin.DecorationOps;
import io.izzel.arclight.mixin.Local;
import io.papermc.paper.adventure.PaperAdventure;
import io.papermc.paper.command.brigadier.MessageComponentSerializer;
import io.papermc.paper.command.brigadier.UpstreamRootNode;
import io.papermc.paper.configuration.GlobalConfiguration;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.ExecutionCommandSource;
import net.minecraft.commands.ParseBox;
import net.minecraft.commands.SuggestionBox;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundCommandsPacket;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.server.level.ServerPlayer;
import org.bukkit.Bukkit;
import org.bukkit.event.command.UnknownCommandEvent;
import org.bukkit.event.player.PlayerCommandSendEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;

@Mixin(Commands.class)
public abstract class CommandsMixin implements CommandsBridge {

    @Shadow @Final private ParseBox parseBox;
    @Shadow @Final private SuggestionBox suggestionBox;
    @Shadow public abstract void performPrefixedCommand(CommandSourceStack source, String command);

    public CommandDispatcher<CommandSourceStack> upstreamDispatcher;

    @Inject(method = "<init>(Ljava/util/function/Consumer;)V", at = @At("RETURN"),
        locals = LocalCapture.CAPTURE_FAILHARD, require = 1, allow = 1)
    private void arclight$bindDispatcher(Consumer<CommandDispatcher<CommandSourceStack>> registration, CallbackInfo ci,
                                         CommandDispatcher<CommandSourceStack> dispatcher) {
        this.upstreamDispatcher = new CommandDispatcher<>(new UpstreamRootNode(dispatcher.getRoot(), java.util.List.of(
            ((CommandBoxBridge<?>) this.parseBox).bridge$downstreamRoot(),
            ((CommandBoxBridge<?>) this.suggestionBox).bridge$downstreamRoot()
        )));
        this.upstreamDispatcher.setConsumer(ExecutionCommandSource.resultConsumer());
    }

    @ShadowConstructor
    public void arclight$constructor(Consumer<CommandDispatcher<CommandSourceStack>> registration) {
        throw new AssertionError();
    }

    @CreateConstructor
    public void arclight$constructor() {
        this.arclight$constructor(dispatcher -> {});
        this.upstreamDispatcher = new BukkitDispatcher(this.upstreamDispatcher.getRoot());
        this.upstreamDispatcher.setConsumer(ExecutionCommandSource.resultConsumer());
    }

    public void performPrefixedCommand(CommandSourceStack commandSourceStack, String s, String label) {
        this.performPrefixedCommand(commandSourceStack, s);
    }

    // NeoForge can replace the parse result before execution. Capture the dispatch origin first.
    @Inject(method = "performCommand(Lnet/minecraft/commands/CommandSourceStack;Lnet/minecraft/commands/ParseBox$Result;Ljava/lang/String;)V", at = @At("HEAD"), require = 1, allow = 1)
    private static void arclight$dispatchOrigin(CommandSourceStack source, ParseBox.Result command, String text, CallbackInfo ci,
            @Share("arclight$bukkitDispatch") LocalBooleanRef bukkit) {
        bukkit.set(command instanceof CommandsBridge.BukkitResult);
    }

    // Forge handles event veto exceptions in the same catch as execution exceptions.
    @Inject(method = "performCommand(Lnet/minecraft/commands/CommandSourceStack;Lnet/minecraft/commands/ParseBox$Result;Ljava/lang/String;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/commands/Commands;executeCommandInContext(Lnet/minecraft/commands/CommandSourceStack;Ljava/util/function/Consumer;)V"), require = 1, allow = 1)
    private static void arclight$beginExecution(CallbackInfo ci, @Share("arclight$executing") LocalBooleanRef executing) {
        executing.set(true);
    }

    @Inject(method = "performCommand(Lnet/minecraft/commands/CommandSourceStack;Lnet/minecraft/commands/ParseBox$Result;Ljava/lang/String;)V",
        at = @At(value = "INVOKE", target = "Ljava/lang/Exception;getMessage()Ljava/lang/String;", ordinal = 0, remap = false),
        require = 1, allow = 1)
    private static void arclight$dispatchFailure(CallbackInfo ci, @Share("arclight$bukkitDispatch") LocalBooleanRef bukkit,
            @Share("arclight$executing") LocalBooleanRef executing,
            @com.llamalad7.mixinextras.sugar.Local(ordinal = 0) Exception failure) throws Exception {
        if (bukkit.get() && executing.get()) {
            throw failure;
        }
    }

    @Decorate(method = "finishParsing(Lnet/minecraft/commands/ParseBox$Result;Lnet/minecraft/commands/CommandSourceStack;)Lcom/mojang/brigadier/context/ContextChain;",
        inject = true, at = @At(value = "INVOKE", target = "Lcom/mojang/brigadier/exceptions/CommandSyntaxException;getRawMessage()Lcom/mojang/brigadier/Message;", remap = false),
        require = 1, allow = 1)
    private static void arclight$unknownCommand(ParseBox.Result command, CommandSourceStack sender,
                                                @Local(ordinal = 0) CommandSyntaxException exception) throws Throwable {
        arclight$sendUnknownCommand(sender, command.commandString(), exception);
        DecorationOps.cancel().invoke((ContextChain<CommandSourceStack>) null);
        return;
    }

    @Unique
    private static void arclight$sendUnknownCommand(CommandSourceStack sender, String commandString, CommandSyntaxException exception) {
        var builder = net.kyori.adventure.text.Component.text()
            .color(net.kyori.adventure.text.format.NamedTextColor.RED)
            .append(MessageComponentSerializer.message().deserialize(exception.getRawMessage()));
        if (exception.getInput() != null && exception.getCursor() >= 0) {
            int cursor = Math.min(exception.getInput().length(), exception.getCursor());
            MutableComponent context = Component.empty()
                .withStyle(ChatFormatting.GRAY)
                .withStyle(style -> style.withClickEvent(new ClickEvent.SuggestCommand("/" + net.minecraft.util.StringUtil.filterText(commandString))));
            if (cursor > 10) {
                context.append(CommonComponents.ELLIPSIS);
            }
            context.append(exception.getInput().substring(Math.max(0, cursor - 10), cursor));
            if (cursor < exception.getInput().length()) {
                context.append(Component.literal(exception.getInput().substring(cursor)).withStyle(ChatFormatting.RED, ChatFormatting.UNDERLINE));
            }
            context.append(Component.translatable("command.context.here").withStyle(ChatFormatting.RED, ChatFormatting.ITALIC));
            builder.append(net.kyori.adventure.text.Component.newline()).append(PaperAdventure.asAdventure(context));
        }
        var event = new UnknownCommandEvent((io.papermc.paper.command.brigadier.CommandSourceStack) (Object) sender, commandString,
            !GlobalConfiguration.get().messages.sendCommandParseFailureMessage ? null : builder.build());
        Bukkit.getPluginManager().callEvent(event);
        var message = event.message();
        if (message != null) {
            // Do not add a red parent style to the listener's replacement component.
            ((CommandSourceStackBridge) sender).bridge$sendFailure(PaperAdventure.asVanilla(message), false);
        }
    }

    /**
     * @author IzzelAliz
     * @reason Keep the loader merge and synchronous Bukkit filtering around Paper's async tree events.
     */
    @Overwrite
    public void sendCommands(ServerPlayer player) {
        player.level().getServer().invalidateConsoleCommandTree();
        if (!GlobalConfiguration.get().commands.tabCompletion) {
            player.connection.send(new ClientboundCommandsPacket(new RootCommandNode<>(), arclight$nodeInspector()));
            return;
        }
        // Snapshot only the root's children before crossing threads. Retain the live
        // root identity as a redirect target, as required by the adopted dispatcher.
        CommandNode<CommandSourceStack> sourceRoot = ((UpstreamRootNode) this.upstreamDispatcher.getRoot()).getSourceOfTruth();
        RootCommandNode<CommandSourceStack> snapshot = new RootCommandNode<>();
        for (CommandNode<CommandSourceStack> child : new java.util.ArrayList<>(sourceRoot.getChildren())) {
            snapshot.addChild(child);
        }
        CommandSourceStack source = player.createCommandSourceStack();
        ((io.izzel.arclight.common.bridge.core.commands.CommandsSendTreeBridge) (Object) this).bridge$sendCommandTree(player, node -> {
            Map<CommandNode<CommandSourceStack>, CommandNode<CommandSourceStack>> map = Maps.newIdentityHashMap();
            map.put(sourceRoot, node);
            map.put(snapshot, node);
            bridge$forge$mergeNode(snapshot, node, map, source, ctx -> 0,
                suggest -> (com.mojang.brigadier.suggestion.SuggestionProvider<CommandSourceStack>) suggest);
        }, (node, labels) -> {
            PlayerCommandSendEvent event = new PlayerCommandSendEvent(((ServerPlayerBridge) player).bridge$getBukkitEntity(), new LinkedHashSet<>(labels));
            Bukkit.getPluginManager().callEvent(event);
            for (String label : labels) {
                if (!event.getCommands().contains(label)) {
                    CommandNodeHooks.removeCommand(node, label);
                }
            }
            player.connection.send(new ClientboundCommandsPacket(bridge$forge$filterCommandTree(player, node), arclight$nodeInspector()));
        });
    }

    private static ClientboundCommandsPacket.NodeInspector<CommandSourceStack> arclight$nodeInspector() {
        var server = io.izzel.arclight.common.mod.server.ArclightServer.getMinecraftServer();
        CommandSourceStack noPermissionSource = new CommandSourceStack(net.minecraft.commands.CommandSource.NULL,
            net.minecraft.world.phys.Vec3.ZERO, net.minecraft.world.phys.Vec2.ZERO, server.findRespawnDimension(),
            PermissionSet.NO_PERMISSIONS, server, null);
        return new ClientboundCommandsPacket.NodeInspector<>() {
            @Override
            public boolean isExecutable(CommandNode<? extends CommandSourceStack> node) {
                return node.getCommand() != null;
            }

            @Override
            public boolean isRestricted(CommandNode<? extends CommandSourceStack> node) {
                if (node.getRequirement() instanceof io.izzel.arclight.common.bridge.core.commands.CommandsBridge.RestrictedMarker marker) {
                    return marker.restricted();
                }
                return !(node instanceof RootCommandNode<?>) && node.getRequirement() != null
                    && !((CommandNode<CommandSourceStack>) node).getRequirement().test(noPermissionSource);
            }
        };
    }

    @Override
    public <S extends PermissionSetSupplier, T extends PermissionSetSupplier> void bridge$forge$mergeNode(CommandNode<S> sourceNode, CommandNode<T> resultNode,
                                              Map<CommandNode<S>, CommandNode<T>> sourceToResult,
                                              S canUse, Command<T> execute,
                                              Function<SuggestionProvider<S>, SuggestionProvider<T>> sourceToResultSuggestion) {
        SuggestionBox.fillUsableCommands((CommandNode) sourceNode, (CommandNode) resultNode, canUse, (Map) sourceToResult);
    }
}
