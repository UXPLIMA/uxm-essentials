package com.uxplima.uxmessentials.kits.adapter.inbound.command;

import java.util.List;
import java.util.function.Supplier;

import com.uxplima.uxmessentials.kits.adapter.KitServices;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.ListDisplayMode;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class KitCommands {

    private KitCommands() {}

    public static List<CommandRegistration> all(
            KitServices services,
            Messages messages,
            Supplier<ListDisplayMode> listDisplay,
            Supplier<ListDisplayMode> previewDisplay,
            Scheduler scheduler) {
        return List.of(new KitCommand(services, messages, listDisplay, previewDisplay, scheduler));
    }
}
