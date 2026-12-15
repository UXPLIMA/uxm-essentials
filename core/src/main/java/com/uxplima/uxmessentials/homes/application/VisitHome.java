package com.uxplima.uxmessentials.homes.application;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.homes.application.port.HomeInviteRepository;
import com.uxplima.uxmessentials.homes.application.port.HomeRepository;
import com.uxplima.uxmessentials.homes.application.port.HomeTeleporter;
import com.uxplima.uxmessentials.homes.domain.Home;
import com.uxplima.uxmessentials.homes.domain.HomeError;
import com.uxplima.uxmessentials.homes.domain.HomeSlot;
import com.uxplima.uxmessentials.homes.domain.HomesMessageKey;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;

public final class VisitHome {

    private final HomeRepository repository;
    private final HomeInviteRepository invites;
    private final HomeTeleporter teleporter;
    private final Notifier notifier;
    private final HomeHops hops;
    private final TeleportHome ownTeleport;

    public VisitHome(
            HomeRepository repository,
            HomeInviteRepository invites,
            HomeTeleporter teleporter,
            Notifier notifier,
            HomeHops hops,
            TeleportHome ownTeleport) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.invites = Objects.requireNonNull(invites, "invites");
        this.teleporter = Objects.requireNonNull(teleporter, "teleporter");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.hops = Objects.requireNonNull(hops, "hops");
        this.ownTeleport = Objects.requireNonNull(ownTeleport, "ownTeleport");
    }

    public Result<Unit, HomeError> visit(PlayerRef actor, PlayerRef owner, HomeSlot slot) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(slot, "slot");
        if (actor.uuid().equals(owner.uuid())) {
            return ownTeleport.toSlot(actor, slot);
        }
        Optional<Home> found = repository.findSlot(owner, slot);
        if (found.isEmpty()) {
            notifier.send(
                    actor,
                    HomesMessageKey.HOME_VISIT_NOT_FOUND,
                    Map.of("player", owner.name(), "slot", Integer.toString(slot.displayNumber())));
            return Result.err(HomeError.NOT_FOUND);
        }
        Home home = found.get();
        boolean accessible = home.isPublic() || invites.invites(owner, slot).contains(actor.uuid());
        if (!accessible) {
            notifier.send(actor, HomeError.NOT_ACCESSIBLE.messageKey(), slotPlaceholder(slot));
            return Result.err(HomeError.NOT_ACCESSIBLE);
        }
        if (hops.routes(home)) {
            return hops.travel(actor, home, () -> Result.ok(Optional.empty()));
        }
        notifier.send(actor, HomesMessageKey.HOME_TELEPORTING, slotPlaceholder(slot));
        teleporter.teleportTo(actor, home);
        return Result.ok();
    }

    private static Map<String, String> slotPlaceholder(HomeSlot slot) {
        return Map.of("slot", Integer.toString(slot.displayNumber()));
    }
}
