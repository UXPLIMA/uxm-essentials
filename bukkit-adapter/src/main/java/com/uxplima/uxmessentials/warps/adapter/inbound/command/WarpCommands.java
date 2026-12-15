package com.uxplima.uxmessentials.warps.adapter.inbound.command;

import java.util.List;
import java.util.function.Supplier;

import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.ListDisplayMode;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.warps.adapter.WarpServices;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class WarpCommands {

    private WarpCommands() {}

    public static List<CommandRegistration> all(
            WarpServices services, Messages messages, Supplier<ListDisplayMode> displayMode) {
        return List.of(new WarpCommand(services, messages, displayMode));
    }
}
