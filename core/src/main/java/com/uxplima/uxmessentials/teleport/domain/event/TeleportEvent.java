package com.uxplima.uxmessentials.teleport.domain.event;

import com.uxplima.uxmessentials.shared.domain.DomainEvent;

public sealed interface TeleportEvent extends DomainEvent
        permits TeleportRequested,
                TeleportRequestAccepted,
                TeleportRequestDenied,
                TeleportRequestCancelled,
                TeleportRequestExpired,
                WarmupStarted,
                WarmupCancelled,
                PlayerTeleported,
                BackLocationCaptured,
                SpawnChanged {}
