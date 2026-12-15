package com.uxplima.uxmessentials.staff.adapter.outbound;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.staff.application.port.StaffModeStore;
import com.uxplima.uxmessentials.staff.domain.StaffModeState;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class StaffModeStoreImpl implements StaffModeStore {

    private final Map<UUID, StaffModeState> active = new ConcurrentHashMap<>();

    @Override
    public boolean isActive(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        return active.containsKey(who.uuid());
    }

    @Override
    public void setActive(PlayerRef who, String modeName) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(modeName, "modeName");
        active.put(who.uuid(), new StaffModeState(true, modeName));
    }

    @Override
    public void clear(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        active.remove(who.uuid());
    }

    public List<UUID> activePlayers() {
        return active.keySet().stream().collect(Collectors.toUnmodifiableList());
    }

    public Optional<String> modeOf(UUID player) {
        Objects.requireNonNull(player, "player");
        return Optional.ofNullable(active.get(player)).map(StaffModeState::modeName);
    }
}
