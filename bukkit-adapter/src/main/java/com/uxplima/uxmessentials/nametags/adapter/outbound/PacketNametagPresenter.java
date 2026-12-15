package com.uxplima.uxmessentials.nametags.adapter.outbound;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;

import com.uxplima.uxmessentials.nametags.application.port.NametagVanish;
import com.uxplima.uxmessentials.nametags.domain.NametagConfig;
import com.uxplima.uxmessentials.nametags.domain.NametagFormat;
import com.uxplima.uxmessentials.nametags.domain.NametagVisibility;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.hud.AnimationRegistry;
import com.uxplima.uxmessentials.shared.adapter.outbound.hud.HudText;
import com.uxplima.uxmessentials.shared.adapter.outbound.hud.ReaderText;
import com.uxplima.uxmessentials.shared.adapter.outbound.papi.PlaceholderApiSupport;
import com.uxplima.uxmessentials.shared.adapter.outbound.papi.PlaceholderShield;
import com.uxplima.uxmessentials.shared.adapter.outbound.permission.CatalogPermissionCheck;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.StyledText;
import com.uxplima.uxmessentials.shared.adapter.outbound.team.PlayerTeamCoordinator;
import com.uxplima.uxmessentials.shared.display.ConditionContext;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmlib.nametag.Appearance;
import com.uxplima.uxmlib.nametag.NametagHandle;
import com.uxplima.uxmlib.nametag.NametagRenderer;
import com.uxplima.uxmlib.nametag.PerViewerText;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PacketNametagPresenter {

    private static final double DEFAULT_VIEWER_DISTANCE_BLOCKS = 48.0;

    private final Supplier<NametagConfig> config;
    private final NametagRenderer libRenderer;
    private final AnimationRegistry animations;
    private final NametagVanish vanish;
    private final Supplier<Duration> refreshPeriod;
    private final PlayerTeamCoordinator teams;
    private final BooleanSupplier hideVanillaName;

    private final ReaderText readerText;

    private final Map<UUID, Tracked> live = new ConcurrentHashMap<>();

    public Optional<String> appliedFormat(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        Tracked tracked = live.get(who.uuid());
        return tracked == null ? Optional.empty() : Optional.of(tracked.format().name());
    }

    private final Map<UUID, Position> positionSnapshots = new ConcurrentHashMap<>();

    public PacketNametagPresenter(
            Supplier<NametagConfig> config,
            NametagRenderer libRenderer,
            AnimationRegistry animations,
            NametagVanish vanish,
            Supplier<Duration> refreshPeriod,
            PlayerTeamCoordinator teams,
            BooleanSupplier hideVanillaName,
            ReaderText readerText) {
        this.config = Objects.requireNonNull(config, "config");
        this.libRenderer = Objects.requireNonNull(libRenderer, "libRenderer");
        this.animations = Objects.requireNonNull(animations, "animations");
        this.vanish = Objects.requireNonNull(vanish, "vanish");
        this.refreshPeriod = Objects.requireNonNull(refreshPeriod, "refreshPeriod");
        this.teams = Objects.requireNonNull(teams, "teams");
        this.hideVanillaName = Objects.requireNonNull(hideVanillaName, "hideVanillaName");
        this.readerText = Objects.requireNonNull(readerText, "readerText");
    }

    public void show(Player wearer) {
        Objects.requireNonNull(wearer, "wearer");
        snapshotSelf(wearer);
        if (live.containsKey(wearer.getUniqueId())) {
            update(wearer);
            return;
        }
        Optional<NametagFormat> selected = selectFor(wearer);
        if (selected.isEmpty()) {
            teams.show(wearer);
            return;
        }
        NametagFormat format = selected.get();
        Appearance appearance = NametagAppearanceMapper.toAppearance(format.appearance());
        NametagHandle handle = libRenderer.show(
                wearer,
                appearance,
                viewerSupplier(wearer, format),
                perViewerText(format, wearer),
                Objects.requireNonNull(refreshPeriod.get(), "refreshPeriod"));
        live.put(wearer.getUniqueId(), new Tracked(handle, format));
        if (hideVanillaName.getAsBoolean()) {
            teams.hide(wearer);
        }
    }

    public void update(Player wearer) {
        Objects.requireNonNull(wearer, "wearer");
        snapshotSelf(wearer);
        Tracked tracked = live.get(wearer.getUniqueId());
        if (tracked == null) {
            show(wearer);
            return;
        }
        Optional<NametagFormat> selected = selectFor(wearer);
        if (selected.isEmpty()) {
            remove(wearer.getUniqueId());
            teams.show(wearer);
            return;
        }
        NametagFormat format = selected.get();
        if (!format.name().equals(tracked.format().name())
                || !format.appearance().equals(tracked.format().appearance())) {
            remove(wearer.getUniqueId());
            show(wearer);
        }
    }

    public void refresh(Player wearer) {
        Objects.requireNonNull(wearer, "wearer");
        remove(wearer.getUniqueId());
        show(wearer);
    }

    public void remove(UUID uuid) {
        Objects.requireNonNull(uuid, "uuid");
        Tracked tracked = live.remove(uuid);
        if (tracked != null) {
            tracked.handle().remove();
        }
        teams.clear(uuid);
    }

    public void remove(Player player) {
        Objects.requireNonNull(player, "player");
        Tracked tracked = live.remove(player.getUniqueId());
        if (tracked != null) {
            tracked.handle().remove();
        }
        positionSnapshots.remove(player.getUniqueId());
        teams.clear(player);
    }

    public void removeAll() {
        for (UUID uuid : List.copyOf(live.keySet())) {
            Player wearer = Bukkit.getPlayer(uuid);
            if (wearer != null) {
                teams.show(wearer);
            }
            remove(uuid);
        }
        positionSnapshots.clear();
    }

    public boolean isTracked(UUID uuid) {
        return live.containsKey(uuid);
    }

    int trackedCount() {
        return live.size();
    }

    void trackForTest(Player wearer, NametagHandle handle, NametagFormat format) {
        live.put(wearer.getUniqueId(), new Tracked(handle, format));
    }

    void snapshotForTest(Player player) {
        snapshotSelf(player);
    }

    Optional<NametagFormat> selectFor(Player wearer) {
        Optional<NametagFormat> selected = config.get().select(conditionContext(wearer));
        if (selected.isEmpty()) {
            return Optional.empty();
        }
        NametagFormat format = selected.get();
        if (format.lines().isEmpty() || !format.visibility().showWhen().matches(conditionContext(wearer))) {
            return Optional.empty();
        }
        return selected;
    }

    PerViewerText perViewerText(NametagFormat format, Player wearer) {
        LineCache lineCache = new LineCache();
        UUID wearerId = wearer.getUniqueId();
        return viewer -> dependsOnViewer(format, wearerId)
                ? renderLines(format, wearer, viewer)
                : lineCache.linesFor(animations.tick(), () -> renderLines(format, wearer, wearerId));
    }

    private boolean dependsOnViewer(NametagFormat format, UUID wearerId) {
        for (String line : format.lines()) {
            if (readerText.dependsOnReader(wearerId, line)) {
                return true;
            }
        }
        return false;
    }

    private List<Component> renderLines(NametagFormat format, Player wearer, UUID reader) {
        long frame = animations.tick();
        List<Component> rendered = new ArrayList<>(format.lines().size());
        for (String line : format.lines()) {
            String withName = readerText
                    .forReader(wearer.getUniqueId(), line, reader)
                    .replace("{player}", PlaceholderShield.shield(StyledText.escape(wearer.getName())));
            rendered.add(HudText.render(wearer.getUniqueId(), animations.resolve(withName, frame)));
        }
        return rendered;
    }

    private Supplier<Set<UUID>> viewerSupplier(Player wearer, NametagFormat format) {
        return () -> {
            Set<UUID> uuids = new LinkedHashSet<>();
            for (Player viewer : eligibleViewers(wearer, format)) {
                uuids.add(viewer.getUniqueId());
            }
            return uuids;
        };
    }

    List<Player> eligibleViewers(Player wearer, NametagFormat format) {
        NametagVisibility visibility = format.visibility();
        if (visibility.hideWhileSneaking() && wearer.isSneaking()) {
            return List.of();
        }
        double maxBlocks = cullRadiusBlocks(visibility.viewerDistance());
        List<Player> eligible = new ArrayList<>();
        for (Player viewer : wearer.getTrackedBy()) {
            if (visibility.respectVanish() && !canSee(viewer, wearer)) {
                continue;
            }
            if (maxBlocks != Double.MAX_VALUE && !withinRange(viewer, wearer, maxBlocks)) {
                continue;
            }
            eligible.add(viewer);
        }
        return eligible;
    }

    private boolean canSee(Player viewer, Player wearer) {
        return vanish.canSee(BukkitRefs.toRef(viewer), BukkitRefs.toRef(wearer));
    }

    private boolean withinRange(Player viewer, Player wearer, double maxBlocks) {
        Position viewerPosition = positionSnapshots.get(viewer.getUniqueId());
        Location wearerLocation = wearer.getLocation();
        if (viewerPosition == null || wearerLocation == null) {
            return false;
        }
        Position wearerPosition = BukkitRefs.toPosition(wearerLocation);
        return wearerPosition.distanceTo(viewerPosition) <= maxBlocks;
    }

    private void snapshotSelf(Player player) {
        Location location = player.getLocation();
        if (location != null) {
            positionSnapshots.put(player.getUniqueId(), BukkitRefs.toPosition(location));
        }
    }

    private static double cullRadiusBlocks(OptionalDouble viewerDistance) {
        double blocks = viewerDistance.orElse(DEFAULT_VIEWER_DISTANCE_BLOCKS);
        if (blocks <= 0) {
            return Double.MAX_VALUE;
        }
        return blocks;
    }

    private ConditionContext conditionContext(Player player) {
        return new ConditionContext(
                node -> CatalogPermissionCheck.has(player, node),
                player.getWorld().getName(),
                player.getGameMode().name(),
                PlaceholderApiSupport.markupBridge(player.getUniqueId()));
    }

    private record Tracked(NametagHandle handle, NametagFormat format) {}

    private static final class LineCache {

        private static final long NO_FRAME = Long.MIN_VALUE;

        private long cachedFrame = NO_FRAME;
        private List<Component> cachedLines = List.of();

        List<Component> linesFor(long frame, Supplier<List<Component>> render) {
            if (frame != cachedFrame) {
                cachedLines = render.get();
                cachedFrame = frame;
            }
            return cachedLines;
        }
    }
}
