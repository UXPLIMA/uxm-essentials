package com.uxplima.uxmessentials.staff.application.port;

import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.staff.domain.SavedLoadout;

public interface StaffLoadoutRepository {

    void save(UUID owner, SavedLoadout loadout);

    Optional<SavedLoadout> load(UUID owner);

    void delete(UUID owner);
}
