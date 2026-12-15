package com.uxplima.uxmessentials.warps.domain.event;

import com.uxplima.uxmessentials.shared.domain.DomainProposal;

public sealed interface WarpProposal extends DomainProposal permits WarpCreating, WarpDeleting {}
