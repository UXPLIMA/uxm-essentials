package com.uxplima.uxmessentials.api.query;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import com.uxplima.uxmessentials.api.view.UxmLocation;
import com.uxplima.uxmessentials.api.view.UxmRegion;

public interface UxmRegionsQuery {

    boolean available();

    CompletableFuture<List<UxmRegion>> in(String worldName);

    CompletableFuture<Optional<UxmRegion>> region(String worldName, String id);

    CompletableFuture<List<UxmRegion>> at(UxmLocation where);
}
