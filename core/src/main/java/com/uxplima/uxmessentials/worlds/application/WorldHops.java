package com.uxplima.uxmessentials.worlds.application;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.application.hop.HopCharge;
import com.uxplima.uxmessentials.shared.application.hop.HopDeparture;
import com.uxplima.uxmessentials.shared.application.hop.HopDepartures;
import com.uxplima.uxmessentials.shared.application.hop.HopKind;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.WorldRef;
import com.uxplima.uxmessentials.worlds.domain.ManagedWorld;
import com.uxplima.uxmessentials.worlds.domain.NetworkWorld;
import com.uxplima.uxmessentials.worlds.domain.SpawnCodec;

public final class WorldHops {

    private static final UUID UNKNOWN_UID = new UUID(0L, 0L);
    private static final double FALLBACK_Y = 64.0;

    private final Optional<HopDepartures> visits;
    private final Optional<HopDepartures> staff;
    private final String localServer;

    public WorldHops(Optional<HopDepartures> visits, Optional<HopDepartures> staff, String localServer) {
        this.visits = Objects.requireNonNull(visits, "visits");
        this.staff = Objects.requireNonNull(staff, "staff");
        this.localServer = Objects.requireNonNull(localServer, "localServer");
    }

    public static WorldHops local(String localServer) {
        return new WorldHops(Optional.empty(), Optional.empty(), localServer);
    }

    public boolean enabled() {
        return visits.isPresent() && staff.isPresent();
    }

    public String localServer() {
        return localServer;
    }

    public boolean admit(PlayerRef who, NetworkWorld world, boolean byStaff) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(world, "world");
        return departures(byStaff).admit(who, departureOf(world, byStaff));
    }

    public void send(PlayerRef who, NetworkWorld world, boolean byStaff, Optional<HopCharge> charged) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(world, "world");
        Objects.requireNonNull(charged, "charged");
        departures(byStaff).send(who, departureOf(world, byStaff), charged, Optional.empty());
    }

    private HopDepartures departures(boolean byStaff) {
        return (byStaff ? staff : visits).orElseThrow(() -> new IllegalStateException("world hops are off"));
    }

    static HopDeparture departureOf(NetworkWorld world, boolean byStaff) {
        ManagedWorld managed = world.world();
        String name = managed.name().value();
        WorldRef ref = new WorldRef(managed.knownUid().orElse(UNKNOWN_UID), name);
        Position destination = managed.settings()
                .spawn()
                .flatMap(raw -> SpawnCodec.decode(raw, ref))
                .orElseGet(() -> Position.of(ref, 0, FALLBACK_Y, 0));
        return new HopDeparture(
                HopKind.WORLD,
                new WorldHopTarget(managed.name(), byStaff).encode(),
                world.knownServer().orElseThrow(),
                name,
                destination,
                Optional.empty());
    }
}
