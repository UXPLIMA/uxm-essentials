package com.uxplima.uxmessentials.communication.application.port;

import com.uxplima.uxmessentials.communication.domain.AnnouncerSettings;

public interface AnnouncerSettingsStore {

    AnnouncerSettings load();

    void save(AnnouncerSettings settings);
}
