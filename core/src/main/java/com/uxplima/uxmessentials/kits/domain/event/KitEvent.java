package com.uxplima.uxmessentials.kits.domain.event;

import com.uxplima.uxmessentials.shared.domain.DomainEvent;

public sealed interface KitEvent extends DomainEvent permits KitClaimed {}
