package com.uxplima.uxmessentials.kits.application.port;

import java.util.List;
import java.util.Optional;

import com.uxplima.uxmessentials.kits.domain.KitCategory;

public interface KitCategoryRepository {

    Optional<KitCategory> find(String id);

    List<KitCategory> all();

    void save(KitCategory category);

    void delete(String id);
}
