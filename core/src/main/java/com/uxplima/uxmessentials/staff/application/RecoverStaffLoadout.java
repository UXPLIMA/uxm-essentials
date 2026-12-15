package com.uxplima.uxmessentials.staff.application;

import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;
import com.uxplima.uxmessentials.staff.application.port.StaffLoadoutCapture;
import com.uxplima.uxmessentials.staff.application.port.StaffLoadoutRepository;
import com.uxplima.uxmessentials.staff.application.port.StaffModeStore;
import com.uxplima.uxmessentials.staff.application.port.StaffVanish;
import com.uxplima.uxmessentials.staff.domain.SavedLoadout;
import com.uxplima.uxmessentials.staff.domain.StaffMessageKey;

public final class RecoverStaffLoadout {

    private final StaffModeStore store;
    private final StaffLoadoutRepository loadoutRepository;
    private final StaffLoadoutCapture capture;
    private final StaffVanish vanish;
    private final Notifier notifier;

    public RecoverStaffLoadout(
            StaffModeStore store,
            StaffLoadoutRepository loadoutRepository,
            StaffLoadoutCapture capture,
            StaffVanish vanish,
            Notifier notifier) {
        this.store = Objects.requireNonNull(store, "store");
        this.loadoutRepository = Objects.requireNonNull(loadoutRepository, "loadoutRepository");
        this.capture = Objects.requireNonNull(capture, "capture");
        this.vanish = Objects.requireNonNull(vanish, "vanish");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public Result<Unit, Unit> recover(PlayerRef actor) {
        Objects.requireNonNull(actor, "actor");
        Optional<SavedLoadout> stored = loadoutRepository.load(actor.uuid());
        if (stored.isEmpty()) {
            return Result.err(Unit.INSTANCE);
        }
        SavedLoadout loadout = stored.get();
        boolean restored = capture.restore(actor, loadout);
        if (restored) {
            loadoutRepository.delete(actor.uuid());
        }
        store.clear(actor);
        vanish.setVanished(actor, loadout.vanishedBefore());
        if (restored) {
            notifier.send(actor, StaffMessageKey.STAFF_MODE_RECOVERED);
        }
        return Result.ok();
    }
}
