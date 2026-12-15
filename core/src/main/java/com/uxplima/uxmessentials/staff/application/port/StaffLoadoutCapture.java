package com.uxplima.uxmessentials.staff.application.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.staff.domain.SavedLoadout;

public interface StaffLoadoutCapture {

    SavedLoadout capture(PlayerRef who);

    boolean restore(PlayerRef who, SavedLoadout loadout);

    void applyGadgetHotbar(PlayerRef who, String modeName);
}
