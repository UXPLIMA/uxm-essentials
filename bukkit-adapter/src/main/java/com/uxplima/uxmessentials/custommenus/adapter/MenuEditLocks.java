package com.uxplima.uxmessentials.custommenus.adapter;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.jspecify.annotations.NullMarked;

@NullMarked
public final class MenuEditLocks {

    private final Map<String, Holder> byMenu = new HashMap<>();

    private final Map<UUID, String> byViewer = new HashMap<>();

    public synchronized Optional<String> tryAcquire(String menuId, UUID viewer, String viewerName) {
        Objects.requireNonNull(menuId, "menuId");
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(viewerName, "viewerName");
        Holder held = byMenu.get(menuId);
        if (held != null && !held.uuid().equals(viewer)) {
            return Optional.of(held.name());
        }
        String previous = byViewer.put(viewer, menuId);
        if (previous != null && !previous.equals(menuId)) {
            releaseMenuIfOwnedBy(previous, viewer);
        }
        byMenu.put(menuId, new Holder(viewer, viewerName));
        return Optional.empty();
    }

    public synchronized void release(UUID viewer) {
        Objects.requireNonNull(viewer, "viewer");
        String menuId = byViewer.remove(viewer);
        if (menuId != null) {
            releaseMenuIfOwnedBy(menuId, viewer);
        }
    }

    public synchronized Optional<String> heldBy(String menuId) {
        Objects.requireNonNull(menuId, "menuId");
        Holder held = byMenu.get(menuId);
        return held == null ? Optional.empty() : Optional.of(held.name());
    }

    public synchronized boolean holds(String menuId, UUID viewer) {
        Objects.requireNonNull(menuId, "menuId");
        Objects.requireNonNull(viewer, "viewer");
        Holder held = byMenu.get(menuId);
        return held != null && held.uuid().equals(viewer);
    }

    private void releaseMenuIfOwnedBy(String menuId, UUID viewer) {
        Holder held = byMenu.get(menuId);
        if (held != null && held.uuid().equals(viewer)) {
            byMenu.remove(menuId);
        }
    }

    private record Holder(UUID uuid, String name) {
        private Holder {
            Objects.requireNonNull(uuid, "uuid");
            Objects.requireNonNull(name, "name");
        }
    }
}
