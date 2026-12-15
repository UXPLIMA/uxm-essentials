package com.uxplima.uxmessentials.kits.application.port;

import java.util.List;
import java.util.Optional;

import com.uxplima.uxmessentials.kits.domain.KitDefinition;
import com.uxplima.uxmessentials.kits.domain.KitId;

public interface KitRepository {

    Optional<KitDefinition> find(KitId id);

    List<KitDefinition> all();

    boolean exists(KitId id);

    void save(KitDefinition definition);

    void delete(KitId id);
}
