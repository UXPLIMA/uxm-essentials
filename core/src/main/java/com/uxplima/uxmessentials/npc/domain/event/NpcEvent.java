package com.uxplima.uxmessentials.npc.domain.event;

import com.uxplima.uxmessentials.shared.domain.DomainEvent;

public sealed interface NpcEvent extends DomainEvent permits NpcCreated, NpcMoved, NpcDeleted, NpcRescoped {}
