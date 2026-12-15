package com.uxplima.uxmessentials.playerwarps.domain.event;

import com.uxplima.uxmessentials.shared.domain.DomainProposal;

public sealed interface PlayerWarpProposal extends DomainProposal permits PlayerWarpCreating, PlayerWarpDeleting {}
