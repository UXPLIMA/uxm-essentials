package com.uxplima.uxmessentials.invrollback.domain.event;

import com.uxplima.uxmessentials.shared.domain.DomainEvent;

public sealed interface InvrollbackEvent extends DomainEvent permits SnapshotRestored {}
