package com.uxplima.uxmessentials.moderation.adapter.outbound;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.Collection;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.Predicate;

import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;

import com.uxplima.uxmessentials.moderation.adapter.ModerationSettings;
import com.uxplima.uxmessentials.moderation.application.port.JailCells;
import com.uxplima.uxmessentials.moderation.application.port.JailLocationStore;
import com.uxplima.uxmessentials.moderation.application.port.Sanctions;
import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.moderation.domain.StoredJail;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.StyledText;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.WorldRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class BukkitSanctions implements Sanctions, JailCells {

    private final Server server;
    private final Scheduler scheduler;
    private final ModerationSettings settings;
    private final JailLocationStore jailLocations;
    private final Set<UUID> frozen = ConcurrentHashMap.newKeySet();

    public BukkitSanctions(
            Server server, Scheduler scheduler, ModerationSettings settings, JailLocationStore jailLocations) {
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.jailLocations = Objects.requireNonNull(jailLocations, "jailLocations");
    }

    @Override
    public void kick(PlayerRef target, MessageKey reasonKey, String reasonText) {
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(reasonText, "reasonText");
        Component reason = StyledText.render(reasonText);
        scheduler.onEntity(target, () -> withPlayer(target, player -> player.kick(reason)));
    }

    @Override
    public void kickAddress(String ip, Predicate<PlayerRef> kickable, Function<PlayerRef, String> reasonFor) {
        Objects.requireNonNull(ip, "ip");
        Objects.requireNonNull(kickable, "kickable");
        Objects.requireNonNull(reasonFor, "reasonFor");
        scheduler.onGlobal(() -> {
            for (Player player : server.getOnlinePlayers()) {
                PlayerRef ref = BukkitRefs.toRef(player);
                if (ip.equals(addressOf(player)) && kickable.test(ref)) {
                    kick(ref, ModerationMessageKey.BANIP_KICK, reasonFor.apply(ref));
                }
            }
        });
    }

    private static @Nullable String addressOf(Player player) {
        InetSocketAddress socket = player.getAddress();
        if (socket == null) {
            return null;
        }
        InetAddress address = socket.getAddress();
        return address == null ? null : address.getHostAddress();
    }

    @Override
    public Collection<PlayerRef> onlinePlayers() {
        return server.getOnlinePlayers().stream().map(BukkitRefs::toRef).toList();
    }

    @Override
    public void freeze(PlayerRef target) {
        Objects.requireNonNull(target, "target");
        frozen.add(target.uuid());
    }

    @Override
    public void unfreeze(PlayerRef target) {
        Objects.requireNonNull(target, "target");
        frozen.remove(target.uuid());
    }

    @Override
    public boolean isFrozen(PlayerRef target) {
        Objects.requireNonNull(target, "target");
        return frozen.contains(target.uuid());
    }

    public boolean isFrozen(UUID uuid) {
        return frozen.contains(uuid);
    }

    public void clear() {
        frozen.clear();
    }

    @Override
    public void sendToJail(PlayerRef target, String jail) {
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(jail, "jail");
        Optional<Position> stored =
                jailLocations.find(StoredJail.normalise(jail)).map(StoredJail::location);
        scheduler.onEntity(
                target,
                () -> withPlayer(target, player -> jailLocation(stored, jail).ifPresent(loc -> teleport(player, loc))));
    }

    @Override
    public void releaseFromJail(PlayerRef target) {
        Objects.requireNonNull(target, "target");
        scheduler.onEntity(target, () -> withPlayer(target, this::sendToWorldSpawn));
    }

    @Override
    public void move(PlayerRef target, Position cell, Runnable onLanded, Runnable onMissed) {
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(cell, "cell");
        Objects.requireNonNull(onLanded, "onLanded");
        Objects.requireNonNull(onMissed, "onMissed");
        Player player = server.getPlayer(target.uuid());
        World world = server.getWorld(cell.world().uid());
        World resolved = world == null ? server.getWorld(cell.world().name()) : world;
        if (player == null || resolved == null) {
            onMissed.run();
            return;
        }
        var unused = player.teleportAsync(BukkitRefs.toLocation(resolved, cell)).whenComplete((moved, failure) -> {
            if (failure == null && Boolean.TRUE.equals(moved)) {
                onLanded.run();
            } else {
                onMissed.run();
            }
        });
    }

    @Override
    public boolean hasWorld(WorldRef world) {
        Objects.requireNonNull(world, "world");
        return server.getWorld(world.uid()) != null;
    }

    private Optional<Location> jailLocation(Optional<Position> stored, String jail) {
        Optional<Location> fromStore = stored.flatMap(this::location);
        return fromStore.isPresent() ? fromStore : configJailLocation(jail);
    }

    private Optional<Location> location(Position at) {
        World world = server.getWorld(at.world().uid());
        World byName = world == null ? server.getWorld(at.world().name()) : world;
        return byName == null ? Optional.empty() : Optional.of(BukkitRefs.toLocation(byName, at));
    }

    private Optional<Location> configJailLocation(String jail) {
        return settings.location(jail).flatMap(loc -> {
            World world = server.getWorld(loc.world());
            return world == null ? Optional.empty() : Optional.of(new Location(world, loc.x(), loc.y(), loc.z()));
        });
    }

    private void sendToWorldSpawn(Player player) {
        teleport(player, player.getWorld().getSpawnLocation());
    }

    private static void teleport(Player player, Location to) {
        var ignored = player.teleportAsync(to);
    }

    private void withPlayer(PlayerRef ref, PlayerAction action) {
        Player player = server.getPlayer(ref.uuid());
        if (player != null) {
            action.run(player);
        }
    }

    @FunctionalInterface
    private interface PlayerAction {
        void run(Player player);
    }
}
