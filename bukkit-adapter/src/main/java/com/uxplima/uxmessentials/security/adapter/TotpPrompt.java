package com.uxplima.uxmessentials.security.adapter;

import java.util.function.Consumer;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public interface TotpPrompt {

    void prompt(Player player, PlayerRef viewer, Consumer<String> onSubmit, Runnable onCancel);
}
