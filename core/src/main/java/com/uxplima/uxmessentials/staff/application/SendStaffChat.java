package com.uxplima.uxmessentials.staff.application;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.application.RecentIds;
import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.staff.application.port.StaffChannel;
import com.uxplima.uxmessentials.staff.application.port.StaffChatNetwork;
import com.uxplima.uxmessentials.staff.domain.event.StaffChatSent;

public final class SendStaffChat {

    private final StaffChannel channel;
    private final DomainEventPublisher events;
    private final StaffChatNetwork network;
    private final Scheduler scheduler;
    private final RecentIds received = new RecentIds();

    public SendStaffChat(
            StaffChannel channel, DomainEventPublisher events, StaffChatNetwork network, Scheduler scheduler) {
        this.channel = Objects.requireNonNull(channel, "channel");
        this.events = Objects.requireNonNull(events, "events");
        this.network = Objects.requireNonNull(network, "network");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    public void send(PlayerRef from, String message) {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(message, "message");
        List<PlayerRef> recipients = channel.onlineStaff();
        channel.send(from, recipients, message);
        network.publish(new RemoteStaffChat(UUID.randomUUID(), from, message));
        events.publish(new StaffChatSent(from, message));
    }

    public void receive(RemoteStaffChat chat, String server) {
        Objects.requireNonNull(chat, "chat");
        Objects.requireNonNull(server, "server");
        if (!received.firstTime(chat.id())) {
            return;
        }
        scheduler.onGlobal(() -> channel.sendRemote(server, chat.from(), channel.onlineStaff(), chat.message()));
    }
}
