package com.uxplima.uxmessentials.communication.application.port;

import java.util.List;
import java.util.Optional;

import com.uxplima.uxmessentials.communication.domain.StoredAnnouncement;

public interface AnnouncementStore {

    List<StoredAnnouncement> all();

    List<StoredAnnouncement> enabled();

    Optional<StoredAnnouncement> find(String id);

    boolean exists(String id);

    void save(StoredAnnouncement announcement);

    boolean delete(String id);
}
