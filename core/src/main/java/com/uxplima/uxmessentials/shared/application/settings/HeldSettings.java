package com.uxplima.uxmessentials.shared.application.settings;

import java.util.List;
import java.util.UUID;

public interface HeldSettings {

    boolean holds(UUID player);

    void load(UUID player);

    void forget(UUID player);

    void refresh(UUID player);

    static HeldSettings of(HeldSettings... parts) {
        List<HeldSettings> all = List.of(parts);
        return new HeldSettings() {
            @Override
            public boolean holds(UUID player) {
                return all.stream().allMatch(part -> part.holds(player));
            }

            @Override
            public void load(UUID player) {
                all.forEach(part -> part.load(player));
            }

            @Override
            public void forget(UUID player) {
                all.forEach(part -> part.forget(player));
            }

            @Override
            public void refresh(UUID player) {
                all.forEach(part -> part.refresh(player));
            }
        };
    }
}
