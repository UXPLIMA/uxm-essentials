package com.uxplima.uxmessentials.presence.domain.event;

import com.uxplima.uxmessentials.shared.domain.DomainEvent;

public sealed interface PresenceEvent extends DomainEvent permits WentAfk, ReturnedFromAfk {}
