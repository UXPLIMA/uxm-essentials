package com.uxplima.uxmessentials.itemworld.domain.event;

import com.uxplima.uxmessentials.shared.domain.DomainEvent;

public sealed interface ItemWorldEvent extends DomainEvent permits MobsSpawned, EntitiesPurged {}
