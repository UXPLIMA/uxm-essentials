package com.uxplima.uxmessentials.security.adapter;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public interface PinEntryPrompt {

    enum Step {
        VERIFY,
        CREATE,
        CONFIRM
    }

    boolean typesEntry(Player player);

    void prompt(
            Player player,
            PlayerRef viewer,
            Step step,
            Consumer<String> onSubmit,
            Runnable onCancel,
            BooleanSupplier current);
}
