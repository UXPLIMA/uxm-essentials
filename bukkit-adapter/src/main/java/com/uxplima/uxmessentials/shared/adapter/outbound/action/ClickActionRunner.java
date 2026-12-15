package com.uxplima.uxmessentials.shared.adapter.outbound.action;

import java.util.List;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.domain.action.ClickAction;

public interface ClickActionRunner {

    void run(Player viewer, List<ClickAction> actions, boolean attack);
}
