package com.uxplima.uxmessentials.security.domain.event;

import com.uxplima.uxmessentials.shared.domain.DomainEvent;

public sealed interface SecurityEvent extends DomainEvent
        permits VerificationPassed, VerificationFailed, AccountLockedOut {}
