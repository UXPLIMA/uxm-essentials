package com.uxplima.uxmessentials.playerwarps.application.port;

import java.util.List;

import com.uxplima.uxmessentials.playerwarps.domain.Page;
import com.uxplima.uxmessentials.playerwarps.domain.WarpCard;
import com.uxplima.uxmessentials.playerwarps.domain.WarpQuery;

public interface PlayerWarpBrowse {

    Page<WarpCard> page(WarpQuery query);

    default List<WarpCard> activeSponsors(int limit) {
        return List.of();
    }
}
