package com.uxplima.uxmessentials.tablist.adapter.outbound;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;

import com.uxplima.uxmessentials.tablist.domain.TablistFiller;
import com.uxplima.uxmessentials.tablist.domain.TablistLayout;
import com.uxplima.uxmessentials.tablist.domain.TablistSkinSource;
import com.uxplima.uxmlib.packet.tablist.PlayerInfoEntry;
import com.uxplima.uxmlib.packet.tablist.PlayerInfoGameMode;
import com.uxplima.uxmlib.packet.tablist.PlayerInfoPackets;
import com.uxplima.uxmlib.packet.tablist.TabEntry;
import com.uxplima.uxmlib.packet.tablist.TabListPackets;
import com.uxplima.uxmlib.packet.tablist.TabSkin;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
final class FillerPainter {

    @FunctionalInterface
    interface TextRenderer {
        Component render(Player viewer, String source, long tick);
    }

    private final TabListPackets packets;
    private final @Nullable PlayerInfoPackets batchPackets;
    private final TablistSkinResolver skinResolver;
    private final TextRenderer textRenderer;

    private final Map<UUID, Map<Integer, AppliedFiller>> appliedFillers = new ConcurrentHashMap<>();

    FillerPainter(TabListPackets packets, TablistSkinResolver skinResolver, TextRenderer textRenderer) {
        this.packets = Objects.requireNonNull(packets, "packets");
        this.batchPackets = packets instanceof PlayerInfoPackets supported ? supported : null;
        this.skinResolver = Objects.requireNonNull(skinResolver, "skinResolver");
        this.textRenderer = Objects.requireNonNull(textRenderer, "textRenderer");
    }

    void applyFillers(Player viewer, TablistLayout layout, long tick) {
        applyFillers(viewer, layout, Set.of(), tick);
    }

    void applyFillers(Player viewer, TablistLayout layout, Set<Integer> seatedSlots, long tick) {
        UUID viewerId = viewer.getUniqueId();
        Map<Integer, AppliedFiller> previous = appliedFillers.get(viewerId);
        if (layout.isEmpty()) {
            if (previous != null) {
                removeFillers(viewer, previous);
                appliedFillers.remove(viewerId);
            }
            return;
        }
        Map<Integer, AppliedFiller> next = new LinkedHashMap<>();
        List<PlayerInfoEntry> changed = new ArrayList<>();
        List<UUID> replacedProfiles = new ArrayList<>();
        for (PlannedCell cell : plannedCells(layout, seatedSlots)) {
            paintCell(viewer, layout, cell, tick, previous, next, changed, replacedProfiles);
        }
        removeIds(viewer, replacedProfiles);
        sendChanged(viewer, changed);
        removeStaleFillers(viewer, previous, next.keySet());
        appliedFillers.put(viewerId, next);
    }

    private void paintCell(
            Player viewer,
            TablistLayout layout,
            PlannedCell cell,
            long tick,
            @Nullable Map<Integer, AppliedFiller> previous,
            Map<Integer, AppliedFiller> next,
            List<PlayerInfoEntry> changed,
            List<UUID> replacedProfiles) {
        int slot = cell.slot();
        int order = TablistLayout.slotToListOrder(slot, layout.direction(), layout.gridRows());
        Optional<TablistSkinSource> skinSource = cell.skin();
        Optional<TabSkin> skin = skinSource.flatMap(skinResolver::resolve);
        boolean pending = skinSource.isPresent() && skin.isEmpty();
        Component text = cell.text().isEmpty() ? Component.empty() : textRenderer.render(viewer, cell.text(), tick);
        AppliedFiller desired = new AppliedFiller(text, order, skin.orElse(null), pending);
        AppliedFiller current = previous == null ? null : previous.get(slot);
        if (current != null && desired.equals(current)) {
            next.put(slot, current);
            return;
        }
        UUID id = fillerId(viewer.getUniqueId(), slot);
        if (current != null && !Objects.equals(current.skin(), desired.skin())) {
            replacedProfiles.add(id);
        }
        String profileName = layout.exact() ? "uxm_slot_" + slot : "";
        changed.add(new PlayerInfoEntry(
                id, text, order, skin.orElse(null), profileName, true, 0, PlayerInfoGameMode.SURVIVAL, true));
        next.put(slot, desired);
    }

    private void removeIds(Player viewer, List<UUID> ids) {
        if (!ids.isEmpty()) {
            packets.send(viewer, packets.remove(ids));
        }
    }

    private void sendChanged(Player viewer, List<PlayerInfoEntry> changed) {
        if (changed.isEmpty()) {
            return;
        }
        if (batchPackets != null) {
            batchPackets.sendPacket(viewer, batchPackets.addOrUpdate(changed));
            return;
        }
        for (PlayerInfoEntry entry : changed) {
            packets.send(
                    viewer,
                    packets.addOrUpdate(new TabEntry(
                            entry.id(), entry.displayName(), entry.listOrder(), entry.skin(), entry.name())));
        }
    }

    private record PlannedCell(int slot, String text, Optional<TablistSkinSource> skin) {

        static PlannedCell of(TablistFiller filler, Optional<TablistSkinSource> fallbackSkin) {
            return new PlannedCell(filler.slot(), filler.text(), filler.skin().or(() -> fallbackSkin));
        }
    }

    private List<PlannedCell> plannedCells(TablistLayout layout, Set<Integer> seatedSlots) {
        List<PlannedCell> cells = new ArrayList<>();
        for (TablistFiller filler : materializedFillers(layout)) {
            if (seatedSlots.contains(filler.slot())) {
                continue;
            }
            cells.add(PlannedCell.of(filler, layout.skin()));
        }
        return cells;
    }

    private static List<TablistFiller> materializedFillers(TablistLayout layout) {
        if (!layout.exact()) {
            return layout.fillers();
        }
        Map<Integer, TablistFiller> fixed = new java.util.HashMap<>();
        for (TablistFiller filler : layout.fillers()) {
            fixed.put(filler.slot(), filler);
        }
        List<TablistFiller> cells = new ArrayList<>(layout.capacity());
        for (int slot = 1; slot <= layout.capacity(); slot++) {
            TablistFiller authored = fixed.get(slot);
            cells.add(authored != null ? authored : new TablistFiller(slot, "", Optional.empty()));
        }
        return cells;
    }

    private void removeStaleFillers(
            Player viewer, @Nullable Map<Integer, AppliedFiller> previous, Set<Integer> keptSlots) {
        if (previous == null) {
            return;
        }
        List<UUID> stale = new ArrayList<>();
        for (Integer slot : previous.keySet()) {
            if (!keptSlots.contains(slot)) {
                stale.add(fillerId(viewer.getUniqueId(), slot));
            }
        }
        if (!stale.isEmpty()) {
            packets.send(viewer, packets.remove(stale));
        }
    }

    private void removeFillers(Player viewer, Map<Integer, AppliedFiller> painted) {
        List<UUID> ids = new ArrayList<>(painted.size());
        for (Integer slot : painted.keySet()) {
            ids.add(fillerId(viewer.getUniqueId(), slot));
        }
        if (!ids.isEmpty()) {
            packets.send(viewer, packets.remove(ids));
        }
    }

    Set<UUID> fillerIdsFor(Player viewer) {
        Map<Integer, AppliedFiller> painted = appliedFillers.get(viewer.getUniqueId());
        if (painted == null || painted.isEmpty()) {
            return Set.of();
        }
        Set<UUID> ids = new java.util.HashSet<>(painted.size());
        for (Integer slot : painted.keySet()) {
            ids.add(fillerId(viewer.getUniqueId(), slot));
        }
        return ids;
    }

    Set<UUID> plannedFillerIds(Player viewer, TablistLayout layout, Set<Integer> seatedSlots) {
        if (layout.isEmpty()) {
            return Set.of();
        }
        List<TablistFiller> planned = materializedFillers(layout);
        Set<UUID> ids = new java.util.HashSet<>(planned.size());
        for (TablistFiller filler : planned) {
            if (seatedSlots.contains(filler.slot())) {
                continue;
            }
            ids.add(fillerId(viewer.getUniqueId(), filler.slot()));
        }
        return ids;
    }

    void clear(Player viewer) {
        Map<Integer, AppliedFiller> painted = appliedFillers.remove(viewer.getUniqueId());
        if (painted != null) {
            removeFillers(viewer, painted);
        }
    }

    void forget(Player viewer) {
        appliedFillers.remove(viewer.getUniqueId());
    }

    private static UUID fillerId(UUID viewer, int slot) {
        return UUID.nameUUIDFromBytes(("uxmf:" + viewer + ":" + slot).getBytes(StandardCharsets.UTF_8));
    }

    private record AppliedFiller(
            Component text, int order, @Nullable TabSkin skin, boolean pending) {}
}
