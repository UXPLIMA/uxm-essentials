package com.uxplima.uxmessentials.vote.domain.event;

import com.uxplima.uxmessentials.shared.domain.DomainEvent;

public sealed interface VoteEvent extends DomainEvent permits VoteReceived, VotePartyTriggered {}
