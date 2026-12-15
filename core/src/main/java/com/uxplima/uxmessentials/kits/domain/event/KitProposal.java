package com.uxplima.uxmessentials.kits.domain.event;

import com.uxplima.uxmessentials.shared.domain.DomainProposal;

public sealed interface KitProposal extends DomainProposal permits KitClaiming {}
