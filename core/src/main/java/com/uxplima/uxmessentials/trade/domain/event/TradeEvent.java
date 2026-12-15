package com.uxplima.uxmessentials.trade.domain.event;

import com.uxplima.uxmessentials.shared.domain.DomainEvent;

public sealed interface TradeEvent extends DomainEvent permits TradeCompleted, TradeCancelled {}
