package com.uxplima.uxmessentials.warps.domain.event;

import com.uxplima.uxmessentials.shared.domain.DomainEvent;

public sealed interface WarpEvent extends DomainEvent permits WarpCreated, WarpDeleted, WarpMoved {}
