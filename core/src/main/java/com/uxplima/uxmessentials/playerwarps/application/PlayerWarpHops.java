package com.uxplima.uxmessentials.playerwarps.application;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarp;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerwarpsMessageKey;
import com.uxplima.uxmessentials.shared.application.hop.HopCharge;
import com.uxplima.uxmessentials.shared.application.hop.HopCharges;
import com.uxplima.uxmessentials.shared.application.hop.HopDeparture;
import com.uxplima.uxmessentials.shared.application.hop.HopDepartures;
import com.uxplima.uxmessentials.shared.application.hop.HopKind;
import com.uxplima.uxmessentials.shared.application.hop.HopNotice;
import com.uxplima.uxmessentials.shared.application.hop.HopSettlement;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.warps.domain.WarpCost;

public final class PlayerWarpHops {

    private final Optional<HopDepartures> departures;
    private final HopCharges charges;
    private final PlayerWarpHopResolver resolver;
    private final Notifier notifier;

    public PlayerWarpHops(
            Optional<HopDepartures> departures, HopCharges charges, PlayerWarpHopResolver resolver, Notifier notifier) {
        this.departures = Objects.requireNonNull(departures, "departures");
        this.charges = Objects.requireNonNull(charges, "charges");
        this.resolver = Objects.requireNonNull(resolver, "resolver");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public boolean routeOpen(PlayerRef who, PlayerWarp warp) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(warp, "warp");
        if (departures.isPresent()) {
            return true;
        }
        notifier.send(
                who,
                PlayerwarpsMessageKey.PWARP_CROSS_SERVER_OFF,
                Map.of("warp", warp.name().value(), "server", warp.serverId().orElseThrow()));
        return false;
    }

    public boolean admit(PlayerRef who, PlayerWarp warp) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(warp, "warp");
        if (departures.isEmpty()) {
            return routeOpen(who, warp);
        }
        return departures.get().admit(who, departureOf(warp));
    }

    public void send(PlayerRef who, PlayerWarp warp, Optional<WarpCost> charged) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(warp, "warp");
        Objects.requireNonNull(charged, "charged");
        Optional<HopCharge> charge = charged.map(cost -> new HopCharge(cost.amount(), cost.currencyId()));
        HopDeparture departure = departureOf(warp);
        if (departures.isPresent()) {
            departures.get().send(who, departure, charge, Optional.of(new HopSettlement(departure.target())));
            return;
        }
        charges.fail(
                resolver,
                who,
                charge,
                HopNotice.UNAVAILABLE,
                Map.of("server", departure.targetServer()),
                departure.label());
    }

    static HopDeparture departureOf(PlayerWarp warp) {
        return new HopDeparture(
                HopKind.PLAYER_WARP,
                Long.toString(warp.id().orElseThrow().value()),
                warp.serverId().orElseThrow(),
                warp.name().value(),
                warp.location(),
                warp.ownCooldown());
    }
}
