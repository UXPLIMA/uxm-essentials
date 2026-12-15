package com.uxplima.uxmessentials.scoreboard.domain.event;

import com.uxplima.uxmessentials.shared.domain.DomainEvent;

public sealed interface ScoreboardEvent extends DomainEvent permits ScoreboardVisibilityToggled {}
