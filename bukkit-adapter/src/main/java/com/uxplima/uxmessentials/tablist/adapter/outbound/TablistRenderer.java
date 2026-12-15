package com.uxplima.uxmessentials.tablist.adapter.outbound;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;

import com.uxplima.uxmessentials.shared.adapter.outbound.hud.AnimationRegistry;
import com.uxplima.uxmessentials.shared.adapter.outbound.hud.BuiltinTokens;
import com.uxplima.uxmessentials.shared.adapter.outbound.hud.HudText;
import com.uxplima.uxmessentials.shared.adapter.outbound.hud.ReaderText;
import com.uxplima.uxmessentials.shared.adapter.outbound.papi.PlaceholderApiSupport;
import com.uxplima.uxmessentials.shared.adapter.outbound.permission.CatalogPermissionCheck;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.display.ConditionContext;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.tablist.domain.TablistContent;
import com.uxplima.uxmessentials.tablist.domain.TablistFormat;
import com.uxplima.uxmessentials.tablist.domain.TablistFormatConfig;
import com.uxplima.uxmessentials.tablist.domain.TablistLayout;
import com.uxplima.uxmessentials.tablist.domain.TablistLayoutDesign;
import com.uxplima.uxmessentials.tablist.domain.TablistRosterGroup;
import com.uxplima.uxmessentials.tablist.domain.VirtualTabCell;
import com.uxplima.uxmessentials.tablist.domain.VirtualTabGrid;
import com.uxplima.uxmessentials.tablist.domain.VirtualTabPlanner;
import com.uxplima.uxmlib.hud.Tablist;
import com.uxplima.uxmlib.packet.tablist.TabListPackets;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class TablistRenderer {

    private final Tablist tablist;

    private final Supplier<? extends Collection<? extends Player>> roster;

    private final Supplier<TablistFormatConfig> formats;
    private final AnimationRegistry animations;

    private final Map<UUID, Boolean> appliedHeaderFooter = new ConcurrentHashMap<>();

    private final Map<UUID, String> appliedFormat = new ConcurrentHashMap<>();

    public Optional<String> appliedFormat(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        return Optional.ofNullable(appliedFormat.get(who.uuid()));
    }

    private final RealPlayerRowPainter rowPainter;

    private final FillerPainter fillerPainter;

    private static final String DESIGN_ID = "tablist";

    private final AtomicReference<Seating> seating = new AtomicReference<>();

    private final @Nullable TablistSuppression suppression;

    private final @Nullable ReaderNames readerNames;

    private static final ReaderText HUD_TEXT = ReaderText.forServer(who -> ReaderText.Affix.NONE);

    public TablistRenderer(
            Supplier<TablistFormatConfig> formats,
            AnimationRegistry animations,
            TabListPackets packets,
            TablistSkinResolver skinResolver,
            Supplier<? extends Collection<? extends Player>> viewers,
            Scheduler scheduler) {
        this(formats, animations, packets, skinResolver, viewers, scheduler, null);
    }

    public TablistRenderer(
            Supplier<TablistFormatConfig> formats,
            AnimationRegistry animations,
            TabListPackets packets,
            TablistSkinResolver skinResolver,
            Supplier<? extends Collection<? extends Player>> viewers,
            Scheduler scheduler,
            @Nullable TablistSuppression suppression) {
        this(formats, animations, packets, skinResolver, viewers, scheduler, suppression, null);
    }

    public TablistRenderer(
            Supplier<TablistFormatConfig> formats,
            AnimationRegistry animations,
            TabListPackets packets,
            TablistSkinResolver skinResolver,
            Supplier<? extends Collection<? extends Player>> viewers,
            Scheduler scheduler,
            @Nullable TablistSuppression suppression,
            @Nullable ReaderNames readerNames) {
        this.formats = Objects.requireNonNull(formats, "formats");
        this.animations = Objects.requireNonNull(animations, "animations");
        Objects.requireNonNull(packets, "packets");
        Objects.requireNonNull(skinResolver, "skinResolver");
        Objects.requireNonNull(viewers, "viewers");
        Objects.requireNonNull(scheduler, "scheduler");
        this.tablist = new Tablist();
        this.roster = viewers;
        this.rowPainter = new RealPlayerRowPainter(
                packets, skinResolver, this::renderName, animations::tick, viewers, scheduler, readerNames);
        this.fillerPainter = new FillerPainter(packets, skinResolver, this::render);
        this.suppression = suppression;
        this.readerNames = readerNames;
    }

    public TablistRenderer(
            Supplier<TablistFormatConfig> formats,
            AnimationRegistry animations,
            TabListPackets packets,
            TablistSkinResolver skinResolver,
            Scheduler scheduler) {
        this(formats, animations, packets, skinResolver, Bukkit::getOnlinePlayers, scheduler, null);
    }

    public void renderFor(Player player) {
        Objects.requireNonNull(player, "player");
        if (readerNames != null) {
            readerNames.watch(player);
        }
        ConditionContext ctx = conditionContext(player);
        long tick = animations.tick();
        Optional<TablistFormat> selected = formats.get().select(ctx);
        if (selected.isEmpty()) {
            clear(player);
            return;
        }
        TablistFormat format = selected.get();
        TablistContent content = format.content();
        if (content.suppressedIn(player.getWorld().getName())) {
            clear(player);
            return;
        }
        appliedFormat.put(player.getUniqueId(), format.name());
        applyHeaderFooter(player, content, tick);
        Seating seating = seating(format.layout(), tick);
        rowPainter.applyRow(player, format, seat(seating, player, format.layout()), tick);
        if (suppression != null) {
            suppression.apply(player, format.suppressRealPlayers(), keptEntries(player, format.layout(), seating));
        }
        fillerPainter.applyFillers(player, format.layout(), seating.slots(), tick);
    }

    private RealPlayerRowPainter.@Nullable RowSeat seat(Seating seating, Player player, TablistLayout layout) {
        RosterSeat seated = seating.seats().get(player.getUniqueId());
        if (seated == null) {
            return null;
        }
        int order = TablistLayout.slotToListOrder(seated.slot(), layout.direction(), layout.gridRows());
        return new RealPlayerRowPainter.RowSeat(seated.text(), order);
    }

    private Set<UUID> keptEntries(Player viewer, TablistLayout layout, Seating seating) {
        Set<UUID> kept = new java.util.HashSet<>(fillerPainter.plannedFillerIds(viewer, layout, seating.slots()));
        kept.addAll(seating.seats().keySet());
        return kept;
    }

    private Seating seating(TablistLayout layout, long tick) {
        Seating memo = seating.get();
        if (memo != null && memo.tick() == tick && memo.layout() == layout) {
            return memo;
        }
        Seating planned = planSeating(layout, tick);
        seating.set(planned);
        return planned;
    }

    private Seating planSeating(TablistLayout layout, long tick) {
        if (!layout.hasGroups()) {
            return new Seating(tick, layout, Map.of(), Set.of());
        }
        TablistLayoutDesign design;
        try {
            design = layout.design(DESIGN_ID);
        } catch (IllegalArgumentException rejected) {
            return new Seating(tick, layout, Map.of(), Set.of());
        }
        Map<String, TablistRosterGroup> groups = new LinkedHashMap<>();
        for (TablistRosterGroup group : layout.groups()) {
            groups.put(group.id(), group);
        }
        VirtualTabGrid<Player> grid = VirtualTabPlanner.plan(design, occupants(layout), Player::getUniqueId);
        Map<UUID, RosterSeat> seats = new LinkedHashMap<>();
        Set<Integer> slots = new java.util.HashSet<>();
        for (VirtualTabCell<Player> cell : grid.cells()) {
            if (!(cell.content() instanceof VirtualTabCell.Player<Player> occupied)) {
                continue;
            }
            TablistRosterGroup group = groups.get(occupied.groupId());
            if (group == null) {
                continue;
            }
            seats.put(occupied.occupant().getUniqueId(), new RosterSeat(cell.slot(), group.text()));
            slots.add(cell.slot());
        }
        return new Seating(tick, layout, Map.copyOf(seats), Set.copyOf(slots));
    }

    private record RosterSeat(int slot, String text) {}

    private record Seating(long tick, TablistLayout layout, Map<UUID, RosterSeat> seats, Set<Integer> slots) {}

    private Map<String, List<Player>> occupants(TablistLayout layout) {
        if (!layout.hasGroups()) {
            return Map.of();
        }
        List<Player> candidates = new ArrayList<>(roster.get());
        candidates.removeIf(candidate -> !candidate.isOnline());
        candidates.sort(Comparator.comparing(candidate -> candidate.getName().toLowerCase(Locale.ROOT)));
        Map<String, List<Player>> byGroup = new LinkedHashMap<>();
        for (TablistRosterGroup group : layout.groups()) {
            List<Player> matching = new ArrayList<>(candidates.size());
            for (Player candidate : candidates) {
                if (group.condition().matches(conditionContext(candidate))) {
                    matching.add(candidate);
                }
            }
            byGroup.put(group.id(), matching);
        }
        return byGroup;
    }

    public void repaintSkinsFor(Player viewer) {
        Objects.requireNonNull(viewer, "viewer");
        rowPainter.repaintSkinsFor(viewer);
    }

    public void clear(Player player) {
        Objects.requireNonNull(player, "player");
        tablist.clear(player);
        appliedHeaderFooter.remove(player.getUniqueId());
        appliedFormat.remove(player.getUniqueId());
        fillerPainter.clear(player);
        rowPainter.resetRow(player);
        if (suppression != null) {
            suppression.disable(player);
        }
    }

    public void forget(Player player) {
        Objects.requireNonNull(player, "player");
        tablist.clear(player);
        appliedHeaderFooter.remove(player.getUniqueId());
        appliedFormat.remove(player.getUniqueId());
        fillerPainter.forget(player);
        rowPainter.forget(player);
        if (readerNames != null) {
            readerNames.forget(player);
        }
        if (suppression != null) {
            suppression.forget(player);
        }
    }

    private void applyHeaderFooter(Player player, TablistContent content, long tick) {
        UUID uuid = player.getUniqueId();
        if (content.isBlank()) {
            if (appliedHeaderFooter.remove(uuid) != null) {
                tablist.clear(player);
            }
            return;
        }
        tablist.set(player, joinLines(player, content.header(), tick), joinLines(player, content.footer(), tick));
        appliedHeaderFooter.put(uuid, Boolean.TRUE);
    }

    private ConditionContext conditionContext(Player player) {
        return new ConditionContext(
                node -> CatalogPermissionCheck.has(player, node),
                player.getWorld().getName(),
                player.getGameMode().name(),
                PlaceholderApiSupport.markupBridge(player.getUniqueId()));
    }

    private Component joinLines(Player player, List<String> sources, long tick) {
        return Component.join(JoinConfiguration.newlines(), renderAll(player, sources, tick));
    }

    private List<Component> renderAll(Player player, List<String> sources, long tick) {
        List<Component> rendered = new ArrayList<>(sources.size());
        for (String source : sources) {
            rendered.add(render(player, source, tick));
        }
        return rendered;
    }

    private Component render(Player player, String source, long tick) {
        return renderName(player, source, tick, player.getUniqueId());
    }

    private Component renderName(Player target, String source, long tick, UUID reader) {
        ReaderText text = readerNames == null ? HUD_TEXT : readerNames.text();
        String line = text.forReader(target.getUniqueId(), source, reader);
        String withTokens = BuiltinTokens.apply(target, animations.resolve(line, tick));
        return HudText.render(target.getUniqueId(), withTokens);
    }
}
