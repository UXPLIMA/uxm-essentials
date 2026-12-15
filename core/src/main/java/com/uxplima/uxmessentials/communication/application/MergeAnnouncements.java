package com.uxplima.uxmessentials.communication.application;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.communication.application.port.AnnouncementStore;
import com.uxplima.uxmessentials.communication.application.port.AnnouncerSettingsStore;
import com.uxplima.uxmessentials.communication.domain.Announcement;
import com.uxplima.uxmessentials.communication.domain.AnnouncerConfig;
import com.uxplima.uxmessentials.communication.domain.AnnouncerSettings;
import com.uxplima.uxmessentials.communication.domain.StoredAnnouncement;

public final class MergeAnnouncements {

    private final AnnouncementStore store;
    private final AnnouncerSettingsStore settingsStore;

    public MergeAnnouncements(AnnouncementStore store, AnnouncerSettingsStore settingsStore) {
        this.store = Objects.requireNonNull(store, "store");
        this.settingsStore = Objects.requireNonNull(settingsStore, "settingsStore");
    }

    public AnnouncerConfig merge(AnnouncerConfig config) {
        Objects.requireNonNull(config, "config");
        Map<String, Announcement> stored = new LinkedHashMap<>();
        for (StoredAnnouncement announcement : store.enabled()) {
            stored.put(announcement.id(), announcement.toAnnouncement());
        }
        List<Announcement> merged = new ArrayList<>();
        for (Announcement fromConfig : config.announcements()) {
            merged.add(stored.getOrDefault(fromConfig.id(), fromConfig));
        }
        for (Announcement fromStore : stored.values()) {
            if (config.announcements().stream().noneMatch(a -> a.id().equals(fromStore.id()))) {
                merged.add(fromStore);
            }
        }
        if (merged.isEmpty()) {
            return AnnouncerConfig.empty();
        }
        AnnouncerSettings settings = settingsStore.load();
        AnnouncerConfig withAnnouncements =
                new AnnouncerConfig(config.defaultInterval(), config.minOnlinePlayers(), config.ordering(), merged);
        return settings.applyTo(withAnnouncements);
    }
}
