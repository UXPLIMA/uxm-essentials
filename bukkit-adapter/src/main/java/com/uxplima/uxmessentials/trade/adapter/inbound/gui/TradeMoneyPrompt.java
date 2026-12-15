package com.uxplima.uxmessentials.trade.adapter.inbound.gui;

import java.util.function.Consumer;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
@FunctionalInterface
public interface TradeMoneyPrompt {

    void prompt(Player player, PlayerRef viewer, String currencyId, Consumer<String> onSubmit, Runnable onCancel);
}
