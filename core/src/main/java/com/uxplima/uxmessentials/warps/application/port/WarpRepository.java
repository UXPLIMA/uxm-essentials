package com.uxplima.uxmessentials.warps.application.port;

import java.util.List;
import java.util.Optional;

import com.uxplima.uxmessentials.warps.domain.Warp;
import com.uxplima.uxmessentials.warps.domain.WarpName;

public interface WarpRepository {

    Optional<Warp> find(WarpName name);

    List<Warp> all();

    boolean exists(WarpName name);

    void save(Warp warp);

    void delete(WarpName name);

    void rate(WarpName name, java.util.UUID player, double rating);

    double averageRating(WarpName name);
}
