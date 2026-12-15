package com.uxplima.uxmessentials.staff.adapter;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

import com.uxplima.uxmessentials.shared.adapter.outbound.bus.Bus;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.StaffActions;
import com.uxplima.uxmessentials.shared.adapter.outbound.event.InProcessDomainEventPublisher;
import com.uxplima.uxmessentials.shared.application.module.KernelPorts;
import com.uxplima.uxmessentials.shared.domain.DomainEvent;
import com.uxplima.uxmessentials.staff.adapter.StaffWiring.StaffSeams;
import com.uxplima.uxmessentials.staff.adapter.outbound.MessagingStaffAlerts;
import com.uxplima.uxmessentials.staff.domain.event.StaffModeEntered;
import com.uxplima.uxmessentials.staff.domain.event.StaffModeExited;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
final class StaffAlertWiring {

    private StaffAlertWiring() {}

    static @Nullable Consumer<DomainEvent> subscribe(
            StaffSeams seams,
            StaffSettings settings,
            KernelPorts kernel,
            InProcessDomainEventPublisher events,
            Bus bus,
            BooleanSupplier running) {
        if (seams.staffAudience().isEmpty()) {
            return null;
        }
        MessagingStaffAlerts alerts = new MessagingStaffAlerts(
                seams.staffAudience().get(),
                kernel.messageSink(),
                kernel.messages(),
                kernel.scheduler(),
                settings.staffChatNode(),
                new StaffActions(bus.publisher()));
        bus.registry().register(alerts.listener(running));
        Consumer<DomainEvent> subscriber = event -> dispatch(alerts, event);
        events.subscribe(subscriber);
        return subscriber;
    }

    private static void dispatch(MessagingStaffAlerts alerts, DomainEvent event) {
        if (event instanceof StaffModeEntered entered) {
            alerts.announceEnter(entered.staff());
        } else if (event instanceof StaffModeExited exited) {
            alerts.announceExit(exited.staff());
        }
    }
}
