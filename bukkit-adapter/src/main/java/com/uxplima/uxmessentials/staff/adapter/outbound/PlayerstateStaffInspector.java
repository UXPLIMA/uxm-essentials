package com.uxplima.uxmessentials.staff.adapter.outbound;

import java.util.Objects;

import com.uxplima.uxmessentials.playerstate.application.OpenContainer;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.staff.application.port.StaffInspector;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PlayerstateStaffInspector implements StaffInspector {

    private final OpenContainer openContainer;

    public PlayerstateStaffInspector(OpenContainer openContainer) {
        this.openContainer = Objects.requireNonNull(openContainer, "openContainer");
    }

    @Override
    public void inspect(PlayerRef looker, PlayerRef target) {
        Objects.requireNonNull(looker, "looker");
        Objects.requireNonNull(target, "target");
        openContainer.openInventory(looker, target);
    }
}
