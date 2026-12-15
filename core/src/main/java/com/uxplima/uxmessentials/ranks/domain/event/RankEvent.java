package com.uxplima.uxmessentials.ranks.domain.event;

import com.uxplima.uxmessentials.shared.domain.DomainEvent;

public sealed interface RankEvent extends DomainEvent permits PlayerRankedUp, PlayerRankSet, PlayerPrestiged {}
