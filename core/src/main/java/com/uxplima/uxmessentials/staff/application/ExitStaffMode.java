package com.uxplima.uxmessentials.staff.application;

import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;
import com.uxplima.uxmessentials.staff.application.port.StaffLoadoutCapture;
import com.uxplima.uxmessentials.staff.application.port.StaffLoadoutRepository;
import com.uxplima.uxmessentials.staff.application.port.StaffModeStore;
import com.uxplima.uxmessentials.staff.application.port.StaffVanish;
import com.uxplima.uxmessentials.staff.domain.SavedLoadout;
import com.uxplima.uxmessentials.staff.domain.StaffMessageKey;
import com.uxplima.uxmessentials.staff.domain.event.StaffModeExited;

public final class ExitStaffMode {

    private final StaffModeStore store;
    private final StaffLoadoutRepository loadoutRepository;
    private final StaffLoadoutCapture capture;
    private final StaffVanish vanish;
    private final Notifier notifier;
    private final DomainEventPublisher events;

    public ExitStaffMode(
            StaffModeStore store,
            StaffLoadoutRepository loadoutRepository,
            StaffLoadoutCapture capture,
            StaffVanish vanish,
            Notifier notifier,
            DomainEventPublisher events) {
        this.store = Objects.requireNonNull(store, "store");
        this.loadoutRepository = Objects.requireNonNull(loadoutRepository, "loadoutRepository");
        this.capture = Objects.requireNonNull(capture, "capture");
        this.vanish = Objects.requireNonNull(vanish, "vanish");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.events = Objects.requireNonNull(events, "events");
    }

    public Result<Unit, Unit> exit(PlayerRef actor) {
        Objects.requireNonNull(actor, "actor");
        if (!store.isActive(actor)) {
            return Result.err(Unit.INSTANCE);
        }
        Optional<SavedLoadout> stored = loadoutRepository.load(actor.uuid());
        boolean restored =
                stored.map(loadout -> capture.restore(actor, loadout)).orElse(true);
        if (restored) {
            loadoutRepository.delete(actor.uuid());
        }
        store.clear(actor);
        vanish.setVanished(actor, stored.map(SavedLoadout::vanishedBefore).orElse(false));
        events.publish(new StaffModeExited(actor));
        notifier.send(actor, StaffMessageKey.STAFF_MODE_OFF);
        return Result.ok();
    }
}
