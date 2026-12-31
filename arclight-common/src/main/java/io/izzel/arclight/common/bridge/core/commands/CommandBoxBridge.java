package io.izzel.arclight.common.bridge.core.commands;

import io.papermc.paper.command.brigadier.UpstreamRootNode;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.ParseContext;

public interface CommandBoxBridge<T extends ParseContext> {

    void bridge$setNodeConverter(NodeConverterBridge<CommandSourceStack, T> converter);

    UpstreamRootNode.DownstreamRootNode<T> bridge$downstreamRoot();
}
