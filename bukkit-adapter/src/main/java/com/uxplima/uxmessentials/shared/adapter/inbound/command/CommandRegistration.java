package com.uxplima.uxmessentials.shared.adapter.inbound.command;

import java.util.List;
import java.util.Optional;

import io.papermc.paper.command.brigadier.CommandSourceStack;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.tree.LiteralCommandNode;

public interface CommandRegistration {

    LiteralCommandNode<CommandSourceStack> build();

    String description();

    default List<String> aliases() {
        return List.of();
    }

    default String commandId() {
        return build().getLiteral();
    }

    default boolean declared() {
        return true;
    }

    default String defaultName() {
        return commandId();
    }

    default List<String> defaultAliases() {
        return aliases();
    }

    default Optional<Command<CommandSourceStack>> guiRoot() {
        return Optional.empty();
    }
}
