package com.uxplima.uxmessentials.staff.domain.event;

import com.uxplima.uxmessentials.shared.domain.DomainEvent;

public sealed interface StaffEvent extends DomainEvent permits StaffModeEntered, StaffModeExited, StaffChatSent {}
