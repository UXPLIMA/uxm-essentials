package com.uxplima.uxmessentials.staff.adapter.outbound;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.staff.application.port.StaffVanish;
import com.uxplima.uxmessentials.vanish.application.ToggleVanish;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class VanishStaffVanish implements StaffVanish {

    private final ToggleVanish toggleVanish;

    public VanishStaffVanish(ToggleVanish toggleVanish) {
        this.toggleVanish = Objects.requireNonNull(toggleVanish, "toggleVanish");
    }

    @Override
    public void setVanished(PlayerRef who, boolean vanished) {
        Objects.requireNonNull(who, "who");
        toggleVanish.setVanished(who, vanished);
    }

    @Override
    public boolean isVanished(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        return toggleVanish.isVanished(who);
    }
}
