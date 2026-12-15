package com.uxplima.uxmessentials.homes.domain;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;

import com.uxplima.uxmessentials.homes.domain.event.HomeCreated;
import com.uxplima.uxmessentials.homes.domain.event.HomeDeleted;
import com.uxplima.uxmessentials.homes.domain.event.HomeEvent;
import com.uxplima.uxmessentials.homes.domain.event.HomeIconChanged;
import com.uxplima.uxmessentials.homes.domain.event.HomeLimitReached;
import com.uxplima.uxmessentials.homes.domain.event.HomeRelocated;
import com.uxplima.uxmessentials.homes.domain.event.HomeRenamed;
import com.uxplima.uxmessentials.homes.domain.event.HomeVisibilityChanged;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.Result;

public final class HomeSet {

    private final PlayerRef owner;
    private final Map<HomeSlot, Home> homes;

    private HomeSet(PlayerRef owner, Map<HomeSlot, Home> homes) {
        this.owner = owner;
        this.homes = homes;
    }

    public static HomeSet of(PlayerRef owner, List<Home> homes) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(homes, "homes");
        Map<HomeSlot, Home> bySlot = newMap();
        for (Home home : homes) {
            bySlot.put(home.slot(), home);
        }
        return new HomeSet(owner, bySlot);
    }

    public static HomeSet empty(PlayerRef owner) {
        return new HomeSet(Objects.requireNonNull(owner, "owner"), newMap());
    }

    public PlayerRef owner() {
        return owner;
    }

    public int count() {
        return homes.size();
    }

    public List<Home> all() {
        return List.copyOf(homes.values());
    }

    public Optional<Home> find(HomeSlot slot) {
        return Optional.ofNullable(homes.get(Objects.requireNonNull(slot, "slot")));
    }

    public Optional<HomeSlot> firstFreeSlot(int maxSlots) {
        for (int index = 0; index < maxSlots; index++) {
            HomeSlot candidate = HomeSlot.of(index);
            if (!homes.containsKey(candidate)) {
                return Optional.of(candidate);
            }
        }
        return Optional.empty();
    }

    public Result<Change, HomeError> createAt(
            HomeSlot slot, Position location, Optional<String> onServer, HomeLimit limit, int maxSlots, Instant now) {
        Objects.requireNonNull(slot, "slot");
        Objects.requireNonNull(location, "location");
        Objects.requireNonNull(onServer, "onServer");
        Objects.requireNonNull(limit, "limit");
        Objects.requireNonNull(now, "now");
        if (slot.index() >= maxSlots) {
            return Result.err(HomeError.SLOT_OUT_OF_RANGE);
        }
        if (homes.containsKey(slot)) {
            return Result.err(HomeError.SLOT_TAKEN);
        }
        if (limit.isReachedAt(count())) {
            return Result.err(HomeError.LIMIT_REACHED);
        }
        Home unplaced = Home.create(owner, slot, location, now);
        Home created = onServer.map(unplaced::onServer).orElse(unplaced);
        return Result.ok(Change.raising(put(created), created, new HomeCreated(owner, slot, location)));
    }

    public Result<Change, HomeError> relocate(
            HomeSlot slot, Position location, Optional<String> onServer, Instant now) {
        Objects.requireNonNull(slot, "slot");
        Objects.requireNonNull(location, "location");
        Objects.requireNonNull(onServer, "onServer");
        Objects.requireNonNull(now, "now");
        Home existing = homes.get(slot);
        if (existing == null) {
            return Result.err(HomeError.NOT_FOUND);
        }
        Home moved = existing.relocatedTo(location, onServer, now);
        return Result.ok(Change.raising(put(moved), moved, new HomeRelocated(owner, slot)));
    }

    public Result<Change, HomeError> renameLabel(HomeSlot slot, Optional<HomeLabel> label, Instant now) {
        Objects.requireNonNull(slot, "slot");
        Objects.requireNonNull(label, "label");
        Objects.requireNonNull(now, "now");
        Home existing = homes.get(slot);
        if (existing == null) {
            return Result.err(HomeError.NOT_FOUND);
        }
        Home relabelled = existing.withLabel(label, now);
        return Result.ok(Change.raising(put(relabelled), relabelled, new HomeRenamed(owner, slot)));
    }

    public Result<Change, HomeError> setIcon(HomeSlot slot, Optional<HomeIcon> icon, Instant now) {
        Objects.requireNonNull(slot, "slot");
        Objects.requireNonNull(icon, "icon");
        Objects.requireNonNull(now, "now");
        Home existing = homes.get(slot);
        if (existing == null) {
            return Result.err(HomeError.NOT_FOUND);
        }
        Home reIconed = existing.withIcon(icon, now);
        return Result.ok(Change.raising(put(reIconed), reIconed, new HomeIconChanged(owner, slot)));
    }

    public Result<Change, HomeError> setVisibility(HomeSlot slot, boolean makePublic, Instant now) {
        Objects.requireNonNull(slot, "slot");
        Objects.requireNonNull(now, "now");
        Home existing = homes.get(slot);
        if (existing == null) {
            return Result.err(HomeError.NOT_FOUND);
        }
        Home updated = existing.withVisibility(makePublic, now);
        return Result.ok(Change.raising(put(updated), updated, new HomeVisibilityChanged(owner, slot)));
    }

    public Result<Change, HomeError> delete(HomeSlot slot) {
        Objects.requireNonNull(slot, "slot");
        Home existing = homes.get(slot);
        if (existing == null) {
            return Result.err(HomeError.NOT_FOUND);
        }
        Map<HomeSlot, Home> next = newMap();
        next.putAll(homes);
        next.remove(slot);
        return Result.ok(Change.raising(new HomeSet(owner, next), existing, new HomeDeleted(owner, slot)));
    }

    public HomeLimitReached limitReached(HomeLimit limit) {
        Objects.requireNonNull(limit, "limit");
        return new HomeLimitReached(owner, count(), limit.cap());
    }

    private HomeSet put(Home home) {
        Map<HomeSlot, Home> next = newMap();
        next.putAll(homes);
        next.put(home.slot(), home);
        return new HomeSet(owner, next);
    }

    private static Map<HomeSlot, Home> newMap() {
        return new TreeMap<>(Comparator.comparingInt(HomeSlot::index));
    }

    public record Change(HomeSet result, Home home, Optional<HomeEvent> event) {

        public Change {
            Objects.requireNonNull(result, "result");
            Objects.requireNonNull(home, "home");
            Objects.requireNonNull(event, "event");
        }

        static Change raising(HomeSet result, Home home, HomeEvent event) {
            return new Change(result, home, Optional.of(event));
        }

        static Change silent(HomeSet result, Home home) {
            return new Change(result, home, Optional.empty());
        }
    }
}
