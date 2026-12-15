package com.uxplima.uxmessentials.shared.adapter.inbound.command;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;

import io.papermc.paper.command.brigadier.CommandSourceStack;

import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmlib.command.CommandGates;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class BrigadierUsage {

    private static final String SPACE = " ";

    private BrigadierUsage() {}

    static String of(LiteralCommandNode<CommandSourceStack> root) {
        Objects.requireNonNull(root, "root");
        return joinChildren(root, false, child -> true);
    }

    static String of(CommandNode<CommandSourceStack> root, CommandSourceStack sender) {
        Objects.requireNonNull(root, "root");
        Objects.requireNonNull(sender, "sender");
        return joinChildren(root, false, child -> CommandGates.shows(child, sender));
    }

    private static String joinChildren(
            CommandNode<CommandSourceStack> node,
            boolean parentExecutable,
            Predicate<CommandNode<CommandSourceStack>> usable) {
        List<CommandNode<CommandSourceStack>> children =
                node.getChildren().stream().filter(usable).toList();
        if (children.isEmpty()) {
            return "";
        }
        if (children.size() == 1) {
            return smartUsage(children.get(0), parentExecutable, usable);
        }
        Set<String> rendered = new LinkedHashSet<>();
        for (CommandNode<CommandSourceStack> child : children) {
            rendered.add(smartUsage(child, false, usable));
        }
        return bracketAlternatives(rendered, parentExecutable);
    }

    private static String smartUsage(
            CommandNode<CommandSourceStack> node, boolean optional, Predicate<CommandNode<CommandSourceStack>> usable) {
        String branch = node.getUsageText();
        if (!node.getChildren().isEmpty()) {
            boolean executable = node.getCommand() != null;
            String deeper = joinChildren(node, executable, usable);
            branch = deeper.isEmpty() ? branch : branch + SPACE + deeper;
        }
        return optional ? "[" + branch + "]" : branch;
    }

    private static String bracketAlternatives(Set<String> rendered, boolean parentExecutable) {
        if (rendered.size() == 1) {
            String only = rendered.iterator().next();
            return parentExecutable ? "[" + only + "]" : only;
        }
        String open = parentExecutable ? "[" : "(";
        String close = parentExecutable ? "]" : ")";
        return open + String.join("|", rendered) + close;
    }
}
