package com.uxplima.uxmessentials.moderation.domain.event;

import com.uxplima.uxmessentials.shared.domain.DomainEvent;

public sealed interface ModerationEvent extends DomainEvent
        permits PlayerMuted,
                MuteInherited,
                PlayerUnmuted,
                PlayerJailed,
                PlayerUnjailed,
                PlayerTempbanned,
                PlayerUnbanned,
                PlayerWarned,
                PlayerIpBanned,
                AltDetected,
                JailLocationDefined,
                JailLocationRemoved {}
