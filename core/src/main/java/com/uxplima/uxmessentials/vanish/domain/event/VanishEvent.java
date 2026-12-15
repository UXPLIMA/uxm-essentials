package com.uxplima.uxmessentials.vanish.domain.event;

import com.uxplima.uxmessentials.shared.domain.DomainEvent;

public sealed interface VanishEvent extends DomainEvent permits VanishToggled {}
