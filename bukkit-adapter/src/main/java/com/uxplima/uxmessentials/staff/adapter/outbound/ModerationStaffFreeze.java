package com.uxplima.uxmessentials.staff.adapter.outbound;

import java.util.Objects;

import com.uxplima.uxmessentials.moderation.application.Freeze;
import com.uxplima.uxmessentials.moderation.application.port.Sanctions;
import com.uxplima.uxmessentials.moderation.domain.ModerationError;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;
import com.uxplima.uxmessentials.staff.application.port.StaffFreeze;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ModerationStaffFreeze implements StaffFreeze {

    private final Freeze freeze;
    private final Sanctions sanctions;

    public ModerationStaffFreeze(Freeze freeze, Sanctions sanctions) {
        this.freeze = Objects.requireNonNull(freeze, "freeze");
        this.sanctions = Objects.requireNonNull(sanctions, "sanctions");
    }

    @Override
    public FreezeOutcome toggle(PlayerRef actor, PlayerRef target) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(target, "target");
        if (sanctions.isFrozen(target)) {
            return freeze.unfreeze(actor, target).isOk() ? FreezeOutcome.UNFROZEN : FreezeOutcome.UNAVAILABLE;
        }
        Result<Unit, ModerationError> result = freeze.freeze(actor, target);
        if (result.isOk()) {
            return FreezeOutcome.FROZEN;
        }
        return result.errorOrThrow() == ModerationError.TARGET_EXEMPT
                ? FreezeOutcome.EXEMPT
                : FreezeOutcome.UNAVAILABLE;
    }

    @Override
    public boolean isFrozen(PlayerRef target) {
        Objects.requireNonNull(target, "target");
        return sanctions.isFrozen(target);
    }
}
