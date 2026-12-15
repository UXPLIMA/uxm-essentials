package com.uxplima.uxmessentials.customcommands.adapter.inbound.command;

import java.util.function.Consumer;

import org.bukkit.entity.Player;

import com.uxplima.uxmlib.gui.input.InputRequest;
import org.jspecify.annotations.NullMarked;

@FunctionalInterface
@NullMarked
public interface WizardPrompt {

    void ask(Player player, InputRequest request, Consumer<String> onSubmit, Runnable onCancel);
}
