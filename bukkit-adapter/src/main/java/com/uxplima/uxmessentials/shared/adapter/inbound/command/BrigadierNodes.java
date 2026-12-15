package com.uxplima.uxmessentials.shared.adapter.inbound.command;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
final class BrigadierNodes {

    private BrigadierNodes() {}

    static LiteralCommandNode<CommandSourceStack> rebindRoot(
            LiteralCommandNode<CommandSourceStack> node,
            String literal,
            @Nullable Command<CommandSourceStack> command) {
        LiteralArgumentBuilder<CommandSourceStack> builder = Commands.literal(literal);
        if (node.getRequirement() != null) {
            builder.requires(node.getRequirement());
        }
        if (command != null) {
            builder.executes(command);
        }
        for (CommandNode<CommandSourceStack> child : node.getChildren()) {
            builder.then(rebindChild(child));
        }
        return builder.build();
    }

    static ArgumentBuilder<CommandSourceStack, ?> rebindChild(CommandNode<CommandSourceStack> child) {
        @SuppressWarnings("unchecked")
        ArgumentBuilder<CommandSourceStack, ?> builder = (ArgumentBuilder<CommandSourceStack, ?>) child.createBuilder();
        if (child.getCommand() != null) {
            builder.executes(child.getCommand());
        }
        for (CommandNode<CommandSourceStack> grandchild : child.getChildren()) {
            builder.then(rebindChild(grandchild));
        }
        return builder;
    }
}
