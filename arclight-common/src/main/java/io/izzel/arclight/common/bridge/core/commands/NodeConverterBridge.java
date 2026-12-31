package io.izzel.arclight.common.bridge.core.commands;

import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.RootCommandNode;
import net.minecraft.server.permissions.PermissionSetSupplier;

public interface NodeConverterBridge<I extends PermissionSetSupplier, O extends PermissionSetSupplier> {

    CommandNode<O> bridge$convertSubtree(CommandNode<I> input);

    void bridge$removeNodeMapping(CommandNode<I> input);

    void bridge$removeSubtreeMapping(CommandNode<I> input);

    void bridge$clearAndReset(RootCommandNode<I> inputRoot, RootCommandNode<O> outputRoot);
}
