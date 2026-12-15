package com.uxplima.uxmessentials.warps.application;

import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.application.hop.HopCharge;
import com.uxplima.uxmessentials.shared.application.hop.HopDeparture;
import com.uxplima.uxmessentials.shared.application.hop.HopDepartures;
import com.uxplima.uxmessentials.shared.application.hop.HopKind;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.warps.domain.Warp;
import com.uxplima.uxmessentials.warps.domain.WarpCost;

public final class WarpHops {

    private final Optional<HopDepartures> departures;
    private final String localServer;

    public WarpHops(Optional<HopDepartures> departures, String localServer) {
        this.departures = Objects.requireNonNull(departures, "departures");
        this.localServer = Objects.requireNonNull(localServer, "localServer");
    }

    public static WarpHops local(String localServer) {
        return new WarpHops(Optional.empty(), localServer);
    }

    public boolean routes(Warp warp) {
        Objects.requireNonNull(warp, "warp");
        return departures.isPresent() && warp.livesElsewhere(localServer);
    }

    public boolean admit(PlayerRef who, Warp warp) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(warp, "warp");
        return departures.orElseThrow().admit(who, departureOf(warp));
    }

    public void send(PlayerRef who, Warp warp, Optional<WarpCost> charged) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(warp, "warp");
        Objects.requireNonNull(charged, "charged");
        Optional<HopCharge> charge = charged.map(cost -> new HopCharge(cost.amount(), cost.currencyId()));
        departures.orElseThrow().send(who, departureOf(warp), charge, Optional.empty());
    }

    static HopDeparture departureOf(Warp warp) {
        return new HopDeparture(
                HopKind.WARP,
                warp.name().value(),
                warp.knownServer().orElseThrow(),
                warp.name().value(),
                warp.location(),
                warp.ownCooldown());
    }
}
