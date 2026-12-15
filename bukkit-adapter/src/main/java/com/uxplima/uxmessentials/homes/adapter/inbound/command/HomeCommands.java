package com.uxplima.uxmessentials.homes.adapter.inbound.command;

import java.util.List;

import com.uxplima.uxmessentials.homes.adapter.HomeServices;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class HomeCommands {

    private HomeCommands() {}

    public static List<CommandRegistration> all(HomeServices services, Messages messages, Scheduler scheduler) {
        return List.of(new HomeCommand(services, messages, scheduler));
    }
}
