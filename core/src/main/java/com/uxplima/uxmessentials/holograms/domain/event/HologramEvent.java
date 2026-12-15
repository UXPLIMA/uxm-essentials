package com.uxplima.uxmessentials.holograms.domain.event;

import com.uxplima.uxmessentials.shared.domain.DomainEvent;

public sealed interface HologramEvent extends DomainEvent permits HologramCreated, HologramDeleted {}
