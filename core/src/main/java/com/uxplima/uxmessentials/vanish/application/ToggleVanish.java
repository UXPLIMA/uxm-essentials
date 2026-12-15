package com.uxplima.uxmessentials.vanish.application;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vanish.application.port.VanishBuffs;
import com.uxplima.uxmessentials.vanish.application.port.VanishBus;
import com.uxplima.uxmessentials.vanish.application.port.VanishLevelResolver;
import com.uxplima.uxmessentials.vanish.application.port.VanishStore;
import com.uxplima.uxmessentials.vanish.application.port.VanishView;
import com.uxplima.uxmessentials.vanish.domain.VanishLevel;
import com.uxplima.uxmessentials.vanish.domain.VanishMessageKey;
import com.uxplima.uxmessentials.vanish.domain.event.VanishToggled;

public final class ToggleVanish {

    private final VanishStore store;
    private final VanishView view;
    private final VanishLevelResolver levels;
    private final Notifier notifier;
    private final VanishBuffs buffs;
    private final VanishBus bus;
    private final DomainEventPublisher events;
    private final RememberVanish remember;

    public ToggleVanish(
            VanishStore store,
            VanishView view,
            VanishLevelResolver levels,
            Notifier notifier,
            VanishBuffs buffs,
            VanishBus bus,
            DomainEventPublisher events,
            RememberVanish remember) {
        this.store = Objects.requireNonNull(store, "store");
        this.view = Objects.requireNonNull(view, "view");
        this.levels = Objects.requireNonNull(levels, "levels");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.buffs = Objects.requireNonNull(buffs, "buffs");
        this.bus = Objects.requireNonNull(bus, "bus");
        this.events = Objects.requireNonNull(events, "events");
        this.remember = Objects.requireNonNull(remember, "remember");
    }

    public boolean toggle(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        if (store.isVanished(who.uuid())) {
            VanishLevel was = store.levelOf(who.uuid()).orElse(VanishLevel.DEFAULT);
            store.reveal(who.uuid());
            remember.revealed(who.uuid());
            view.reveal(who);
            buffs.clear(who);
            notifier.send(who, VanishMessageKey.VANISH_OFF);
            bus.publish(VanishSync.revealed(who));
            events.publish(new VanishToggled(who, false, was));
            return false;
        }
        VanishLevel level = levels.useLevel(who);
        store.vanish(who.uuid(), level);
        remember.vanished(who.uuid(), level);
        view.hide(who, level);
        buffs.apply(who);
        notifier.send(who, VanishMessageKey.VANISH_ON);
        bus.publish(VanishSync.vanished(who, level));
        events.publish(new VanishToggled(who, true, level));
        return true;
    }

    public void setVanished(PlayerRef who, boolean vanished) {
        Objects.requireNonNull(who, "who");
        if (store.isVanished(who.uuid()) != vanished) {
            toggle(who);
        }
    }

    public boolean isVanished(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        return store.isVanished(who.uuid());
    }
}
