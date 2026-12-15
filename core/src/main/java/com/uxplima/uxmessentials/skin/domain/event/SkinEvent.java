package com.uxplima.uxmessentials.skin.domain.event;

import com.uxplima.uxmessentials.shared.domain.DomainEvent;

public sealed interface SkinEvent extends DomainEvent permits SkinChanged, SkinCleared {}
