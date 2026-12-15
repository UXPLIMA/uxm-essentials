package com.uxplima.uxmessentials.tablist.adapter.outbound;

import java.util.Collection;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;
import java.util.function.Supplier;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;

import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.tablist.domain.TablistFormat;
import com.uxplima.uxmessentials.tablist.domain.TablistSkinSource;
import com.uxplima.uxmlib.packet.tablist.TabEntry;
import com.uxplima.uxmlib.packet.tablist.TabListPackets;
import com.uxplima.uxmlib.packet.tablist.TabSkin;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
final class RealPlayerRowPainter {

    private final TabListPackets packets;
    private final TablistSkinResolver skinResolver;
    private final NameRenderer nameRenderer;
    private final @Nullable ReaderNames readerNames;
    private final LongSupplier tickSource;
    private final Supplier<? extends Collection<? extends Player>> viewers;
    private final Scheduler scheduler;

    @FunctionalInterface
    interface NameRenderer {
        Component render(Player target, String source, long tick, UUID reader);
    }

    private final Map<UUID, DrawnName> appliedNameFormat = new ConcurrentHashMap<>();

    private final Map<UUID, Integer> appliedOrder = new ConcurrentHashMap<>();

    private final Map<UUID, AppliedSkin> appliedSkin = new ConcurrentHashMap<>();

    RealPlayerRowPainter(
            TabListPackets packets,
            TablistSkinResolver skinResolver,
            NameRenderer nameRenderer,
            LongSupplier tickSource,
            Supplier<? extends Collection<? extends Player>> viewers,
            Scheduler scheduler,
            @Nullable ReaderNames readerNames) {
        this.packets = Objects.requireNonNull(packets, "packets");
        this.skinResolver = Objects.requireNonNull(skinResolver, "skinResolver");
        this.nameRenderer = Objects.requireNonNull(nameRenderer, "nameRenderer");
        this.readerNames = readerNames;
        this.tickSource = Objects.requireNonNull(tickSource, "tickSource");
        this.viewers = Objects.requireNonNull(viewers, "viewers");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    void applyRow(Player player, TablistFormat format, long tick) {
        applyRow(player, format, null, tick);
    }

    void applyRow(Player player, TablistFormat format, @Nullable RowSeat seat, long tick) {
        Optional<String> nameFormat = seat == null ? format.nameFormat() : Optional.of(seat.nameFormat());
        OptionalInt order = seat == null ? effectiveOrder(format) : OptionalInt.of(seat.order());
        Optional<TablistSkinSource> skinSource = format.skin();
        if (skinSource.isEmpty()) {
            revertSkin(player);
            applyNameFormat(player, nameFormat, tick);
            applyOrder(player, order);
            return;
        }
        applySkinRow(player, skinSource.get(), nameFormat, order, tick);
    }

    record RowSeat(String nameFormat, int order) {
        RowSeat {
            Objects.requireNonNull(nameFormat, "nameFormat");
        }
    }

    void repaintSkinsFor(Player viewer) {
        UUID viewerId = viewer.getUniqueId();
        for (Map.Entry<UUID, AppliedSkin> painted : appliedSkin.entrySet()) {
            UUID targetId = painted.getKey();
            AppliedSkin skin = painted.getValue();
            scheduler.onEntity(new PlayerRef(targetId, skin.name().source()), () -> {
                Player target = Bukkit.getPlayer(targetId);
                if (target != null && target.isOnline()) {
                    repaintSkinFor(viewerId, target, skin);
                }
            });
        }
    }

    void resetRow(Player player) {
        revertSkin(player);
        resetNameAndOrder(player);
    }

    void forget(Player player) {
        UUID uuid = player.getUniqueId();
        appliedSkin.remove(uuid);
        release(uuid);
        resetNameAndOrder(player);
    }

    private void repaintSkinFor(UUID viewerId, Player target, AppliedSkin painted) {
        Optional<TabSkin> skin = skinResolver.resolve(painted.skinSource());
        if (skin.isEmpty()) {
            return;
        }
        Player viewer = Bukkit.getPlayer(viewerId);
        if (viewer == null || !viewer.isOnline()) {
            return;
        }
        long tick = tickSource.getAsLong();
        String source = painted.name().source();
        Component name = source.isEmpty() ? displayName(target) : renderName(target, source, tick);
        TabEntry entry = new TabEntry(target.getUniqueId(), name, painted.order(), skin.get(), target.getName());
        packets.send(viewer, packets.addOrUpdate(entry));
    }

    private static OptionalInt effectiveOrder(TablistFormat format) {
        if (format.sortOrder().isPresent()) {
            return format.sortOrder();
        }
        return format.layout().isEmpty()
                ? OptionalInt.empty()
                : OptionalInt.of(format.layout().realPlayerOrder());
    }

    private void applySkinRow(
            Player player,
            TablistSkinSource skinSource,
            Optional<String> nameFormat,
            OptionalInt sortOrder,
            long tick) {
        Optional<TabSkin> skin = skinResolver.resolve(skinSource);
        if (skin.isEmpty()) {
            revertSkin(player);
            applyNameFormat(player, nameFormat, tick);
            applyOrder(player, sortOrder);
            return;
        }
        UUID uuid = player.getUniqueId();
        int order = sortOrder.orElse(0);
        DrawnName drawn = nameFormat.isPresent()
                ? drawName(player, nameFormat.get(), tick)
                : new DrawnName("", displayName(player), Map.of());
        AppliedSkin desired = new AppliedSkin(drawn, order, skinSource);
        if (desired.equals(appliedSkin.get(uuid))) {
            return;
        }
        resetNameAndOrder(player);
        holdOrRelease(uuid, drawn);
        broadcast(packets.addOrUpdate(new TabEntry(uuid, drawn.everybody(), order, skin.get(), player.getName())));
        appliedSkin.put(uuid, desired);
    }

    private void applyNameFormat(Player player, Optional<String> nameFormat, long tick) {
        UUID uuid = player.getUniqueId();
        if (nameFormat.isEmpty()) {
            if (appliedNameFormat.remove(uuid) != null) {
                release(uuid);
                player.playerListName(null);
            }
            return;
        }
        DrawnName drawn = drawName(player, nameFormat.get(), tick);
        if (drawn.equals(appliedNameFormat.get(uuid))) {
            return;
        }
        holdOrRelease(uuid, drawn);
        player.playerListName(drawn.everybody());
        appliedNameFormat.put(uuid, drawn);
    }

    private void applyOrder(Player player, OptionalInt sortOrder) {
        UUID uuid = player.getUniqueId();
        if (sortOrder.isEmpty()) {
            if (appliedOrder.remove(uuid) != null) {
                player.setPlayerListOrder(0);
            }
            return;
        }
        int order = sortOrder.getAsInt();
        if (Integer.valueOf(order).equals(appliedOrder.get(uuid))) {
            return;
        }
        player.setPlayerListOrder(order);
        appliedOrder.put(uuid, order);
    }

    private void revertSkin(Player player) {
        UUID uuid = player.getUniqueId();
        if (appliedSkin.remove(uuid) == null) {
            return;
        }
        release(uuid);
        TabSkin own = skinResolver
                .resolve(new TablistSkinSource.PlayerName(player.getName()))
                .orElse(null);
        broadcast(packets.addOrUpdate(new TabEntry(uuid, displayName(player), 0, own, player.getName())));
    }

    private void resetNameAndOrder(Player player) {
        UUID uuid = player.getUniqueId();
        if (appliedNameFormat.remove(uuid) != null) {
            release(uuid);
            player.playerListName(null);
        }
        if (appliedOrder.remove(uuid) != null) {
            player.setPlayerListOrder(0);
        }
    }

    private void broadcast(Object packet) {
        for (Player viewer : viewers.get()) {
            packets.send(viewer, packet);
        }
    }

    private Component renderName(Player player, String source, long tick) {
        return nameRenderer.render(player, source, tick, player.getUniqueId());
    }

    private DrawnName drawName(Player player, String source, long tick) {
        UUID uuid = player.getUniqueId();
        if (readerNames == null || !readerNames.text().dependsOnReader(uuid, source)) {
            return new DrawnName(source, renderName(player, source, tick), Map.of());
        }
        Map<Locale, Component> byLanguage = new HashMap<>();
        readerNames
                .readersByLanguage(viewers.get())
                .forEach((language, reader) ->
                        byLanguage.put(language, nameRenderer.render(player, source, tick, reader)));
        Component everybody = nameRenderer.render(player, source, tick, PlayerRef.SYSTEM_UUID);
        return new DrawnName(source, everybody, Map.copyOf(byLanguage));
    }

    private void holdOrRelease(UUID uuid, DrawnName drawn) {
        if (readerNames == null) {
            return;
        }
        if (drawn.byLanguage().isEmpty()) {
            readerNames.release(uuid);
        } else {
            readerNames.hold(uuid, drawn.everybody(), drawn.byLanguage());
        }
    }

    private void release(UUID uuid) {
        if (readerNames != null) {
            readerNames.release(uuid);
        }
    }

    private static Component displayName(Player player) {
        return Component.text(player.getName());
    }

    private record AppliedSkin(DrawnName name, int order, TablistSkinSource skinSource) {}

    private record DrawnName(String source, Component everybody, Map<Locale, Component> byLanguage) {}
}
