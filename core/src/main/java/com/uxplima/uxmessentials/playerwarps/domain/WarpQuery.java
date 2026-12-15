package com.uxplima.uxmessentials.playerwarps.domain;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.domain.Position;

public record WarpQuery(
        Optional<String> category,
        Optional<WarpAccess> access,
        Optional<String> server,
        Optional<UUID> owner,
        Optional<String> search,
        Optional<UUID> favouritesOf,
        boolean onlyActive,
        WarpSort sort,
        int page,
        int pageSize,
        UUID viewer,
        Optional<Position> viewerPosition) {

    public static final int MAX_PAGE_SIZE = 100;

    public WarpQuery {
        Objects.requireNonNull(category, "category");
        Objects.requireNonNull(access, "access");
        Objects.requireNonNull(server, "server");
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(search, "search");
        Objects.requireNonNull(favouritesOf, "favouritesOf");
        Objects.requireNonNull(sort, "sort");
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(viewerPosition, "viewerPosition");
        if (page < 0) {
            throw new IllegalArgumentException("page must not be negative: " + page);
        }
        if (pageSize < 1 || pageSize > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("pageSize must be in 1.." + MAX_PAGE_SIZE + ": " + pageSize);
        }
    }

    public static WarpQuery publicBrowse(UUID viewer, WarpSort sort, int page, int pageSize) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(sort, "sort");
        return new WarpQuery(
                Optional.empty(),
                Optional.of(WarpAccess.PUBLIC),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                true,
                sort,
                page,
                pageSize,
                viewer,
                Optional.empty());
    }
}
