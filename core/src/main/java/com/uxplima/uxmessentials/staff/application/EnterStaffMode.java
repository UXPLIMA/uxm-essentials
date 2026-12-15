package com.uxplima.uxmessentials.staff.application;

import java.util.Objects;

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
import com.uxplima.uxmessentials.staff.domain.event.StaffModeEntered;

public final class EnterStaffMode {

    private final StaffModeStore store;
    private final StaffLoadoutRepository loadoutRepository;
    private final StaffLoadoutCapture capture;
    private final StaffVanish vanish;
    private final Notifier notifier;
    private final DomainEventPublisher events;
    private final RecoverStaffLoadout recover;
    private final String modeName;
    private final boolean vanishOnEnter;

    public EnterStaffMode(
            StaffModeStore store,
            StaffLoadoutRepository loadoutRepository,
            StaffLoadoutCapture capture,
            StaffVanish vanish,
            Notifier notifier,
            DomainEventPublisher events,
            RecoverStaffLoadout recover,
            String modeName,
            boolean vanishOnEnter) {
        this.store = Objects.requireNonNull(store, "store");
        this.loadoutRepository = Objects.requireNonNull(loadoutRepository, "loadoutRepository");
        this.capture = Objects.requireNonNull(capture, "capture");
        this.vanish = Objects.requireNonNull(vanish, "vanish");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.events = Objects.requireNonNull(events, "events");
        this.recover = Objects.requireNonNull(recover, "recover");
        this.modeName = Objects.requireNonNull(modeName, "modeName");
        this.vanishOnEnter = vanishOnEnter;
        if (modeName.isBlank()) {
            throw new IllegalArgumentException("modeName must not be blank");
        }
    }

    public Result<Unit, Unit> enter(PlayerRef actor) {
        Objects.requireNonNull(actor, "actor");
        if (store.isActive(actor)) {
            notifier.send(actor, StaffMessageKey.STAFF_MODE_ALREADY);
            return Result.err(Unit.INSTANCE);
        }
        if (loadoutRepository.load(actor.uuid()).isPresent()) {
            recover.recover(actor);
            return Result.err(Unit.INSTANCE);
        }
        SavedLoadout loadout = capture.capture(actor);
        loadoutRepository.save(actor.uuid(), loadout);
        store.setActive(actor, modeName);
        events.publish(new StaffModeEntered(actor));
        capture.applyGadgetHotbar(actor, modeName);
        vanish.setVanished(actor, vanishOnEnter);
        notifier.send(actor, StaffMessageKey.STAFF_MODE_ON);
        return Result.ok();
    }
}
