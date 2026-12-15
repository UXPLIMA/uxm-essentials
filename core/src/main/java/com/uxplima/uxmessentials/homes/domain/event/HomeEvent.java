package com.uxplima.uxmessentials.homes.domain.event;

import com.uxplima.uxmessentials.shared.domain.DomainEvent;

public sealed interface HomeEvent extends DomainEvent
        permits HomeCreated,
                HomeDeleted,
                HomeLimitReached,
                HomeRelocated,
                HomeRenamed,
                HomeIconChanged,
                HomeVisibilityChanged {}
