package com.uxplima.uxmessentials.security.adapter.outbound.api;

import java.util.Objects;

import com.uxplima.uxmessentials.api.bukkit.event.security.UxmSecurityLockoutEvent;
import com.uxplima.uxmessentials.api.bukkit.event.security.UxmVerificationFailEvent;
import com.uxplima.uxmessentials.api.bukkit.event.security.UxmVerificationPassEvent;
import com.uxplima.uxmessentials.security.domain.event.AccountLockedOut;
import com.uxplima.uxmessentials.security.domain.event.VerificationFailed;
import com.uxplima.uxmessentials.security.domain.event.VerificationPassed;
import com.uxplima.uxmessentials.shared.adapter.outbound.api.EventBridgeRegistry;
import com.uxplima.uxmessentials.shared.adapter.outbound.api.Region;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class SecurityEventBridges {

    private SecurityEventBridges() {}

    public static void register(EventBridgeRegistry registry) {
        Objects.requireNonNull(registry, "registry");
        registry.register(
                VerificationPassed.class,
                UxmVerificationPassEvent.getHandlerList(),
                fact -> new UxmVerificationPassEvent(
                        fact.player().uuid(), fact.player().name()),
                fact -> Region.entity(fact.player()));
        registry.register(
                VerificationFailed.class,
                UxmVerificationFailEvent.getHandlerList(),
                fact -> new UxmVerificationFailEvent(
                        fact.player().uuid(), fact.player().name(), fact.remainingAttempts()),
                fact -> Region.entity(fact.player()));
        registry.register(
                AccountLockedOut.class,
                UxmSecurityLockoutEvent.getHandlerList(),
                fact -> new UxmSecurityLockoutEvent(
                        fact.player().uuid(), fact.player().name(), fact.lockout(), fact.banned()),
                fact -> Region.global());
    }
}
