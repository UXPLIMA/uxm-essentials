package com.uxplima.uxmessentials.playerwarps.domain.event;

import com.uxplima.uxmessentials.shared.domain.DomainEvent;

public sealed interface PlayerWarpEvent extends DomainEvent permits PlayerWarpCreated, PlayerWarpDeleted {}
