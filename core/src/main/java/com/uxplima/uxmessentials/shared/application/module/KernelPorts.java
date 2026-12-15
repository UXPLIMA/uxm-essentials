package com.uxplima.uxmessentials.shared.application.module;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.port.Cooldowns;
import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.application.port.DomainGate;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Permissions;
import com.uxplima.uxmessentials.shared.application.port.PlayerLocator;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.application.port.SkinTextures;
import com.uxplima.uxmessentials.shared.application.port.Warmups;
import com.uxplima.uxmessentials.shared.application.port.WorldLookup;

public record KernelPorts(
        Scheduler scheduler,
        Permissions permissions,
        Cooldowns cooldowns,
        Warmups warmups,
        Messages messages,
        MessageSink messageSink,
        PlayerLookup playerLookup,
        WorldLookup worldLookup,
        PlayerLocator playerLocator,
        DomainEventPublisher events,
        Logger log,
        SkinTextures skins,
        DomainGate gate) {

    public KernelPorts {
        Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(permissions, "permissions");
        Objects.requireNonNull(cooldowns, "cooldowns");
        Objects.requireNonNull(warmups, "warmups");
        Objects.requireNonNull(messages, "messages");
        Objects.requireNonNull(messageSink, "messageSink");
        Objects.requireNonNull(playerLookup, "playerLookup");
        Objects.requireNonNull(worldLookup, "worldLookup");
        Objects.requireNonNull(playerLocator, "playerLocator");
        Objects.requireNonNull(events, "events");
        Objects.requireNonNull(log, "log");
        Objects.requireNonNull(skins, "skins");
        Objects.requireNonNull(gate, "gate");
    }

    public KernelPorts(
            Scheduler scheduler,
            Permissions permissions,
            Cooldowns cooldowns,
            Warmups warmups,
            Messages messages,
            MessageSink messageSink,
            PlayerLookup playerLookup,
            WorldLookup worldLookup,
            PlayerLocator playerLocator,
            DomainEventPublisher events,
            Logger log,
            SkinTextures skins) {
        this(
                scheduler,
                permissions,
                cooldowns,
                warmups,
                messages,
                messageSink,
                playerLookup,
                worldLookup,
                playerLocator,
                events,
                log,
                skins,
                DomainGate.allowAll());
    }

    public KernelPorts(
            Scheduler scheduler,
            Permissions permissions,
            Cooldowns cooldowns,
            Warmups warmups,
            Messages messages,
            MessageSink messageSink,
            PlayerLookup playerLookup,
            WorldLookup worldLookup,
            PlayerLocator playerLocator,
            DomainEventPublisher events,
            Logger log) {
        this(
                scheduler,
                permissions,
                cooldowns,
                warmups,
                messages,
                messageSink,
                playerLookup,
                worldLookup,
                playerLocator,
                events,
                log,
                SkinTextures.none());
    }
}
