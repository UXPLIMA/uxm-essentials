package com.uxplima.uxmessentials.vaults.domain.event;

import com.uxplima.uxmessentials.shared.domain.DomainEvent;

public sealed interface VaultEvent extends DomainEvent permits VaultOpened, VaultContentsChanged {}
