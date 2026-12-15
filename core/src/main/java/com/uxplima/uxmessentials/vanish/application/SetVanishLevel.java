package com.uxplima.uxmessentials.vanish.application;

import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vanish.application.port.VanishBuffs;
import com.uxplima.uxmessentials.vanish.application.port.VanishBus;
import com.uxplima.uxmessentials.vanish.application.port.VanishLevelResolver;
import com.uxplima.uxmessentials.vanish.application.port.VanishStore;
import com.uxplima.uxmessentials.vanish.application.port.VanishView;
import com.uxplima.uxmessentials.vanish.domain.VanishLevel;

public final class SetVanishLevel {

    private final VanishStore store;
    private final VanishView view;
    private final VanishLevelResolver levels;
    private final VanishBuffs buffs;
    private final VanishBus bus;
    private final RememberVanish remember;

    public SetVanishLevel(
            VanishStore store,
            VanishView view,
            VanishLevelResolver levels,
            VanishBuffs buffs,
            VanishBus bus,
            RememberVanish remember) {
        this.store = Objects.requireNonNull(store, "store");
        this.view = Objects.requireNonNull(view, "view");
        this.levels = Objects.requireNonNull(levels, "levels");
        this.buffs = Objects.requireNonNull(buffs, "buffs");
        this.bus = Objects.requireNonNull(bus, "bus");
        this.remember = Objects.requireNonNull(remember, "remember");
    }

    public Optional<VanishLevel> reapply(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        if (!store.isVanished(who.uuid())) {
            buffs.settle(who);
            return Optional.empty();
        }
        VanishLevel level = levels.useLevel(who);
        Optional<VanishLevel> before = store.levelOf(who.uuid());
        store.vanish(who.uuid(), level);
        if (!before.equals(Optional.of(level))) {
            remember.vanished(who.uuid(), level);
        }
        view.hide(who, level);
        buffs.apply(who);
        bus.publish(VanishSync.vanished(who, level));
        return Optional.of(level);
    }
}
