package com.uxplima.uxmessentials.bossbar.domain.event;

import com.uxplima.uxmessentials.shared.domain.DomainEvent;

public sealed interface BossBarEvent extends DomainEvent permits BossBarVisibilityToggled {}
