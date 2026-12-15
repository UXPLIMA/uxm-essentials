package com.uxplima.uxmessentials.homes.application;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import com.uxplima.uxmessentials.homes.domain.Home;
import com.uxplima.uxmessentials.homes.domain.HomeCost;
import com.uxplima.uxmessentials.homes.domain.HomeError;
import com.uxplima.uxmessentials.homes.domain.HomeLabel;
import com.uxplima.uxmessentials.homes.domain.HomeSlot;
import com.uxplima.uxmessentials.shared.application.hop.HopCharge;
import com.uxplima.uxmessentials.shared.application.hop.HopDeparture;
import com.uxplima.uxmessentials.shared.application.hop.HopDepartures;
import com.uxplima.uxmessentials.shared.application.hop.HopKind;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;

public final class HomeHops {

    private final Optional<HopDepartures> departures;
    private final PlayerLookup players;
    private final String localServer;
    private final boolean recordsServer;

    public HomeHops(
            Optional<HopDepartures> departures, PlayerLookup players, String localServer, boolean recordsServer) {
        this.departures = Objects.requireNonNull(departures, "departures");
        this.players = Objects.requireNonNull(players, "players");
        this.localServer = Objects.requireNonNull(localServer, "localServer");
        this.recordsServer = recordsServer;
    }

    public static HomeHops local(PlayerLookup players, String localServer, boolean recordsServer) {
        return new HomeHops(Optional.empty(), players, localServer, recordsServer);
    }

    public String localServer() {
        return localServer;
    }

    public Optional<String> recordedServer() {
        return recordsServer ? Optional.of(localServer) : Optional.empty();
    }

    public boolean routes(Home home) {
        Objects.requireNonNull(home, "home");
        return departures.isPresent() && home.livesElsewhere(localServer);
    }

    public Result<Unit, HomeError> travel(
            PlayerRef who, Home home, Supplier<Result<Optional<HomeCost>, HomeError>> charge) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(home, "home");
        Objects.requireNonNull(charge, "charge");
        HopDepartures hop = departures.orElseThrow();
        if (!players.isOnline(who.uuid())) {
            return Result.err(HomeError.TELEPORT_REFUSED);
        }
        HopDeparture departure = departureOf(home);
        if (!hop.admit(who, departure)) {
            return Result.err(HomeError.TELEPORT_REFUSED);
        }
        Result<Optional<HomeCost>, HomeError> charged = charge.get();
        if (charged.isErr()) {
            return Result.err(charged.errorOrThrow());
        }
        Optional<HopCharge> carried =
                charged.orElseThrow().map(cost -> new HopCharge(cost.amount(), cost.currencyId()));
        hop.send(who, departure, carried, Optional.empty());
        return Result.ok();
    }

    static HopDeparture departureOf(Home home) {
        return new HopDeparture(
                HopKind.HOME,
                targetOf(home.owner().uuid(), home.slot()),
                home.knownServer().orElseThrow(),
                labelOf(home),
                home.location(),
                Optional.empty());
    }

    static String labelOf(Home home) {
        return home.label()
                .map(HomeLabel::value)
                .orElseGet(() -> Integer.toString(home.slot().displayNumber()));
    }

    static String targetOf(UUID owner, HomeSlot slot) {
        return owner + ":" + slot.index();
    }
}
