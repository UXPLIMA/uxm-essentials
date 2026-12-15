package com.uxplima.uxmessentials.commandcontrol.adapter.outbound;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.mojang.brigadier.tree.RootCommandNode;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class CommandTreePruner {

    private CommandTreePruner() {}

    public static void prune(RootCommandNode<?> root, Predicate<String> walk, Predicate<String> visible) {
        Objects.requireNonNull(root, "root");
        Objects.requireNonNull(walk, "walk");
        Objects.requireNonNull(visible, "visible");
        for (CommandNode<?> command : root.getChildren()) {
            if (command instanceof LiteralCommandNode<?> && walk.test(command.getName())) {
                pruneBelow(command, command.getName(), visible);
            }
        }
    }

    private static void pruneBelow(CommandNode<?> node, String path, Predicate<String> visible) {
        List<String> removed = new ArrayList<>();
        for (CommandNode<?> child : node.getChildren()) {
            if (!(child instanceof LiteralCommandNode<?>)) {
                continue;
            }
            String childPath = path + " " + child.getName();
            if (visible.test(childPath)) {
                pruneBelow(child, childPath, visible);
            } else {
                removed.add(child.getName());
            }
        }
        removed.forEach(node::removeCommand);
    }
}
