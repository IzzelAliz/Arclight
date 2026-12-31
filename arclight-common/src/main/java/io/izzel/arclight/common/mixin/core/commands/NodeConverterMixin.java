package io.izzel.arclight.common.mixin.core.commands;

import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.RootCommandNode;
import io.izzel.arclight.common.bridge.core.commands.NodeConverterBridge;
import net.minecraft.commands.CommandBox;
import net.minecraft.server.permissions.PermissionSetSupplier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import java.util.List;
import java.util.Map;

@Mixin(CommandBox.NodeConverter.class)
public abstract class NodeConverterMixin<I extends PermissionSetSupplier, O extends PermissionSetSupplier> implements NodeConverterBridge<I, O> {

    @Shadow @Final private Map<CommandNode<I>, CommandNode<O>> clonedNodes;
    @Shadow @Final private List<CommandNode<I>> postponedNodes;

    @Shadow protected abstract void discoverNodes(CommandNode<I> input);
    @Shadow protected abstract void resolvePostponedNodes(CommandNode<I> input);
    @Shadow protected abstract void linkNodes(CommandNode<I> input, CommandNode<O> output);

    @Override
    public CommandNode<O> bridge$convertSubtree(CommandNode<I> input) {
        this.postponedNodes.clear();
        this.discoverNodes(input);
        for (CommandNode<I> node : this.postponedNodes) {
            this.resolvePostponedNodes(node);
        }
        this.postponedNodes.clear();
        this.arclight$linkSubtree(input);
        return this.clonedNodes.get(input);
    }

    @Unique
    private void arclight$linkSubtree(CommandNode<I> input) {
        this.linkNodes(input, this.clonedNodes.get(input));
        for (CommandNode<I> child : input.getChildren()) {
            this.arclight$linkSubtree(child);
        }
    }

    @Override
    public void bridge$removeNodeMapping(CommandNode<I> input) {
        this.clonedNodes.remove(input);
    }

    @Override
    public void bridge$removeSubtreeMapping(CommandNode<I> input) {
        if (this.clonedNodes.remove(input) != null) {
            for (CommandNode<I> child : input.getChildren()) {
                this.bridge$removeSubtreeMapping(child);
            }
        }
    }

    @Override
    public void bridge$clearAndReset(RootCommandNode<I> inputRoot, RootCommandNode<O> outputRoot) {
        this.clonedNodes.clear();
        this.postponedNodes.clear();
        this.clonedNodes.put(inputRoot, outputRoot);
    }
}
