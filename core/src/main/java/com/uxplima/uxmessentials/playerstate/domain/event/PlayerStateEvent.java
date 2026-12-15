package com.uxplima.uxmessentials.playerstate.domain.event;

import com.uxplima.uxmessentials.shared.domain.DomainEvent;

public sealed interface PlayerStateEvent extends DomainEvent
        permits GodToggled, FlyToggled, GameModeChanged, SpeedChanged, Healed, Fed {}
