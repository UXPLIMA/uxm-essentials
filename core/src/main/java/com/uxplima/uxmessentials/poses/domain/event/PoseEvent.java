package com.uxplima.uxmessentials.poses.domain.event;

import com.uxplima.uxmessentials.shared.domain.DomainEvent;

public sealed interface PoseEvent extends DomainEvent permits PoseStarted, PoseEnded {}
