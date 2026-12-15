package com.uxplima.uxmessentials.homes.domain.event;

import com.uxplima.uxmessentials.shared.domain.DomainProposal;

public sealed interface HomeProposal extends DomainProposal permits HomeCreating, HomeDeleting, HomeRelocating {}
