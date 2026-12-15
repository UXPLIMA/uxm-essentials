package com.uxplima.uxmessentials.api.query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.api.view.UxmLocation;
import com.uxplima.uxmessentials.api.view.UxmRegion;

public interface UxmGuardQuery {

    boolean allowed(UUID player, String action, UxmLocation where);

    boolean allowedWorld(String action, UxmLocation where);

    boolean isAction(String action);

    List<UxmRegion> within(UxmLocation where, int radius);

    int claimDistance();

    Optional<String> behaviour(UUID player, String key);

    void registerActions(List<String> ids);
}
