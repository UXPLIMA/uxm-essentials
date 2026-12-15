package com.uxplima.uxmessentials.persistence.communication;

import java.util.Objects;

import com.uxplima.uxmessentials.communication.application.port.AnnouncementStore;
import com.uxplima.uxmessentials.communication.application.port.AnnouncerSettingsStore;
import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class AnnouncementStores {

    private AnnouncementStores() {}

    public static AnnouncementStore jooq(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new JooqAnnouncementStore(persistence.dsl());
    }

    public static AnnouncerSettingsStore settings(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new JooqAnnouncerSettingsStore(persistence.dsl());
    }
}
