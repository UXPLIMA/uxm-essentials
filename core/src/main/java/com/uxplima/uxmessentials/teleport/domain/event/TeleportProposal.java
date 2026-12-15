package com.uxplima.uxmessentials.teleport.domain.event;

import com.uxplima.uxmessentials.shared.domain.DomainProposal;

public sealed interface TeleportProposal extends DomainProposal permits PlayerTeleporting {}
