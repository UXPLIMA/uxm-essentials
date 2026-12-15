package com.uxplima.uxmessentials.moderation.application.port;

import java.util.List;
import java.util.Optional;

import com.uxplima.uxmessentials.moderation.domain.StoredJail;

public interface JailLocationStore {

    void save(StoredJail jail);

    boolean exists(String name);

    Optional<StoredJail> find(String name);

    boolean delete(String name);

    List<String> names();
}
