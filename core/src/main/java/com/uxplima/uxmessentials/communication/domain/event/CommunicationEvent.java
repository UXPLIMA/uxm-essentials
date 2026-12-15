package com.uxplima.uxmessentials.communication.domain.event;

import com.uxplima.uxmessentials.shared.domain.DomainEvent;

public sealed interface CommunicationEvent extends DomainEvent permits BroadcastOptOutToggled, AnnouncerReloaded {}
