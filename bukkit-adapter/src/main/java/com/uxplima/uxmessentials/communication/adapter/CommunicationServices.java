package com.uxplima.uxmessentials.communication.adapter;

import java.util.Objects;

import com.uxplima.uxmessentials.communication.application.BroadcastOptOut;
import com.uxplima.uxmessentials.communication.application.NextAnnouncement;
import com.uxplima.uxmessentials.communication.application.ResolveDeathMessage;
import com.uxplima.uxmessentials.communication.application.ResolveJoinMessage;
import com.uxplima.uxmessentials.communication.application.ResolveQuitMessage;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record CommunicationServices(
        ResolveJoinMessage resolveJoin,
        ResolveQuitMessage resolveQuit,
        ResolveDeathMessage resolveDeath,
        NextAnnouncement nextAnnouncement,
        BroadcastOptOut broadcastOptOut) {

    public CommunicationServices {
        Objects.requireNonNull(resolveJoin, "resolveJoin");
        Objects.requireNonNull(resolveQuit, "resolveQuit");
        Objects.requireNonNull(resolveDeath, "resolveDeath");
        Objects.requireNonNull(nextAnnouncement, "nextAnnouncement");
        Objects.requireNonNull(broadcastOptOut, "broadcastOptOut");
    }
}
