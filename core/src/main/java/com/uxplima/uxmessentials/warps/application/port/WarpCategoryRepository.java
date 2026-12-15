package com.uxplima.uxmessentials.warps.application.port;

import java.util.List;
import java.util.Optional;

import com.uxplima.uxmessentials.warps.domain.WarpCategory;

public interface WarpCategoryRepository {

    Optional<WarpCategory> find(String id);

    List<WarpCategory> all();

    void save(WarpCategory category);

    void delete(String id);
}
