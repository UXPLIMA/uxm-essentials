package com.uxplima.uxmessentials.moderation.adapter.outbound.api;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.api.bukkit.event.moderation.UxmAltDetectedEvent;
import com.uxplima.uxmessentials.api.bukkit.event.moderation.UxmIpBanEvent;
import com.uxplima.uxmessentials.api.bukkit.event.moderation.UxmJailLocationDefineEvent;
import com.uxplima.uxmessentials.api.bukkit.event.moderation.UxmJailLocationRemoveEvent;
import com.uxplima.uxmessentials.api.bukkit.event.moderation.UxmPlayerJailEvent;
import com.uxplima.uxmessentials.api.bukkit.event.moderation.UxmPlayerMuteEvent;
import com.uxplima.uxmessentials.api.bukkit.event.moderation.UxmPlayerTempbanEvent;
import com.uxplima.uxmessentials.api.bukkit.event.moderation.UxmPlayerUnbanEvent;
import com.uxplima.uxmessentials.api.bukkit.event.moderation.UxmPlayerUnjailEvent;
import com.uxplima.uxmessentials.api.bukkit.event.moderation.UxmPlayerUnmuteEvent;
import com.uxplima.uxmessentials.api.bukkit.event.moderation.UxmPlayerWarnEvent;
import com.uxplima.uxmessentials.api.view.UxmIssuer;
import com.uxplima.uxmessentials.moderation.application.Ban;
import com.uxplima.uxmessentials.moderation.domain.Issuer;
import com.uxplima.uxmessentials.moderation.domain.MuteState;
import com.uxplima.uxmessentials.moderation.domain.event.AltDetected;
import com.uxplima.uxmessentials.moderation.domain.event.JailLocationDefined;
import com.uxplima.uxmessentials.moderation.domain.event.JailLocationRemoved;
import com.uxplima.uxmessentials.moderation.domain.event.PlayerIpBanned;
import com.uxplima.uxmessentials.moderation.domain.event.PlayerJailed;
import com.uxplima.uxmessentials.moderation.domain.event.PlayerMuted;
import com.uxplima.uxmessentials.moderation.domain.event.PlayerTempbanned;
import com.uxplima.uxmessentials.moderation.domain.event.PlayerUnbanned;
import com.uxplima.uxmessentials.moderation.domain.event.PlayerUnjailed;
import com.uxplima.uxmessentials.moderation.domain.event.PlayerUnmuted;
import com.uxplima.uxmessentials.moderation.domain.event.PlayerWarned;
import com.uxplima.uxmessentials.shared.adapter.outbound.api.EventBridgeRegistry;
import com.uxplima.uxmessentials.shared.adapter.outbound.api.Region;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ModerationEventBridges {

    private ModerationEventBridges() {}

    public static void register(EventBridgeRegistry registry, Messages messages) {
        Objects.requireNonNull(registry, "registry");
        Objects.requireNonNull(messages, "messages");
        registry.register(
                PlayerMuted.class,
                UxmPlayerMuteEvent.getHandlerList(),
                fact -> new UxmPlayerMuteEvent(
                        fact.target().uuid(),
                        fact.target().name(),
                        issuer(muteIssuer(fact.mute())),
                        muteReason(messages, fact.mute()),
                        muteUntil(fact.mute()),
                        fact.at()),
                fact -> Region.entity(fact.target()));
        registry.register(
                PlayerUnmuted.class,
                UxmPlayerUnmuteEvent.getHandlerList(),
                fact -> new UxmPlayerUnmuteEvent(
                        fact.target().uuid(), fact.target().name(), fact.at()),
                fact -> Region.entity(fact.target()));
        registry.register(
                PlayerJailed.class,
                UxmPlayerJailEvent.getHandlerList(),
                fact -> new UxmPlayerJailEvent(
                        fact.target().uuid(),
                        fact.target().name(),
                        fact.jail().jail(),
                        issuer(fact.jail().issuer()),
                        fact.jail().reason(),
                        fact.jail().until(),
                        fact.at()),
                fact -> Region.entity(fact.target()));
        registry.register(
                PlayerUnjailed.class,
                UxmPlayerUnjailEvent.getHandlerList(),
                fact -> new UxmPlayerUnjailEvent(
                        fact.target().uuid(), fact.target().name(), fact.at()),
                fact -> Region.entity(fact.target()));
        registry.register(
                PlayerTempbanned.class,
                UxmPlayerTempbanEvent.getHandlerList(),
                fact -> new UxmPlayerTempbanEvent(
                        fact.target().uuid(),
                        fact.target().name(),
                        issuer(fact.ban().issuer()),
                        ModerationQueries.reason(
                                messages, fact.ban().reason(), fact.ban().drawnReason()),
                        fact.ban().until(),
                        Ban.endOf(fact.ban()).isEmpty(),
                        fact.at()),
                fact -> Region.entity(fact.target()));
        registry.register(
                PlayerUnbanned.class,
                UxmPlayerUnbanEvent.getHandlerList(),
                fact -> new UxmPlayerUnbanEvent(
                        fact.target().uuid(), fact.target().name(), fact.at()),
                fact -> Region.entity(fact.target()));
        registry.register(
                PlayerWarned.class,
                UxmPlayerWarnEvent.getHandlerList(),
                fact -> new UxmPlayerWarnEvent(
                        fact.target().uuid(),
                        fact.target().name(),
                        issuer(fact.warn().issuer()),
                        fact.warn().reason(),
                        fact.warn().expiresAt(),
                        fact.totalWarnings(),
                        fact.warn().issuedAt()),
                fact -> Region.entity(fact.target()));
        registry.register(
                JailLocationDefined.class,
                UxmJailLocationDefineEvent.getHandlerList(),
                fact -> new UxmJailLocationDefineEvent(
                        fact.definedBy().uuid(), fact.definedBy().name(), fact.jail(), fact.at()),
                fact -> Region.entity(fact.definedBy()));
        registry.register(
                JailLocationRemoved.class,
                UxmJailLocationRemoveEvent.getHandlerList(),
                fact -> new UxmJailLocationRemoveEvent(
                        fact.removedBy().uuid(), fact.removedBy().name(), fact.jail(), fact.at()),
                fact -> Region.entity(fact.removedBy()));
        registry.register(
                PlayerIpBanned.class,
                UxmIpBanEvent.getHandlerList(),
                fact -> new UxmIpBanEvent(
                        fact.ban().ip(),
                        fact.ban().target(),
                        fact.ban().until(),
                        ModerationQueries.reason(
                                messages, fact.ban().reason(), fact.ban().drawnReason()),
                        issuer(fact.ban().issuer()),
                        fact.ban().issuedAt()),
                fact -> Region.global());
        registry.register(
                AltDetected.class,
                UxmAltDetectedEvent.getHandlerList(),
                fact -> new UxmAltDetectedEvent(fact.uuid(), fact.ip(), fact.matched(), fact.kicked()),
                fact -> Region.global());
    }

    private static UxmIssuer issuer(Issuer issuer) {
        return new UxmIssuer(issuer.uuid(), issuer.name());
    }

    private static Issuer muteIssuer(MuteState mute) {
        return switch (mute) {
            case MuteState.Permanent permanent -> permanent.issuer();
            case MuteState.Timed timed -> timed.issuer();
            case MuteState.None ignored -> throw new IllegalStateException("a mute fact carried no mute");
        };
    }

    private static Optional<String> muteReason(Messages messages, MuteState mute) {
        return switch (mute) {
            case MuteState.Permanent permanent ->
                ModerationQueries.reason(messages, permanent.reason(), permanent.drawnReason());
            case MuteState.Timed timed -> ModerationQueries.reason(messages, timed.reason(), timed.drawnReason());
            case MuteState.None ignored -> throw new IllegalStateException("a mute fact carried no mute");
        };
    }

    private static Optional<Instant> muteUntil(MuteState mute) {
        return switch (mute) {
            case MuteState.Permanent ignored -> Optional.empty();
            case MuteState.Timed timed -> Optional.of(timed.until());
            case MuteState.None ignored -> throw new IllegalStateException("a mute fact carried no mute");
        };
    }
}
