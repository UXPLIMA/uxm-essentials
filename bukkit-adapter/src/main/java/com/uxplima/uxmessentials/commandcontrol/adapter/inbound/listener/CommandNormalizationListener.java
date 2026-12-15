package com.uxplima.uxmessentials.commandcontrol.adapter.inbound.listener;

import java.util.Objects;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;

import com.uxplima.uxmessentials.commandcontrol.adapter.CommandControlState;
import com.uxplima.uxmessentials.commandcontrol.domain.CommandLabels;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class CommandNormalizationListener implements Listener {

    private final CommandControlState state;

    public CommandNormalizationListener(CommandControlState state) {
        this.state = Objects.requireNonNull(state, "state");
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        if (!state.current().config().autoLowercaseBaseCommands()) {
            return;
        }
        String message = event.getMessage();
        String normalised = CommandLabels.lowerBaseLabel(message);
        if (!normalised.equals(message)) {
            event.setMessage(normalised);
        }
    }
}
