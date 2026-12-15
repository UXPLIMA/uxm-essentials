package com.uxplima.uxmessentials.shared.adapter.inbound.gui.menu.vocab;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.function.Supplier;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuContext;

public final class LiveDataSources {

    private static final long SNAPSHOT_TIMEOUT_SECONDS = 2;

    private LiveDataSources() {}

    public static void register(MenuBindings bindings, Scheduler scheduler) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(scheduler, "scheduler");
        bindings.list(
                "online-players", ctx -> snapshot(scheduler, () -> onlinePlayers(BukkitRefs.toRef(ctx.viewer()))));
        bindings.list("worlds", ctx -> snapshot(scheduler, LiveDataSources::loadedWorlds));
        bindings.list(
                "self-inventory", ctx -> selfStorage(scheduler, BukkitRefs.toRef(ctx.viewer()), Player::getInventory));
        bindings.list(
                "self-enderchest",
                ctx -> selfStorage(scheduler, BukkitRefs.toRef(ctx.viewer()), Player::getEnderChest));
        registerOnlinePlayerPlaceholders(bindings);
        registerWorldPlaceholders(bindings);
        registerStackPlaceholders(bindings);
    }

    private static void registerOnlinePlayerPlaceholders(MenuBindings bindings) {
        MenuText.text(bindings, "online_player_name", ctx -> online(ctx, OnlinePlayerEntry::name));
        MenuText.text(
                bindings,
                "online_player_uuid",
                ctx -> online(ctx, entry -> entry.uuid().toString()));
        MenuText.text(bindings, "online_player_world", ctx -> online(ctx, OnlinePlayerEntry::world));
        MenuText.text(bindings, "online_player_ping", ctx -> online(ctx, entry -> String.valueOf(entry.ping())));
        MenuText.text(bindings, "online_player_gamemode", ctx -> online(ctx, OnlinePlayerEntry::gameMode));
        MenuText.text(bindings, "online_player_skull", ctx -> online(ctx, entry -> "skull:" + entry.uuid()));
    }

    private static void registerWorldPlaceholders(MenuBindings bindings) {
        MenuText.text(bindings, "worlds_name", ctx -> world(ctx, WorldEntry::name));
        MenuText.text(bindings, "worlds_environment", ctx -> world(ctx, WorldEntry::environment));
        MenuText.text(bindings, "worlds_players", ctx -> world(ctx, entry -> String.valueOf(entry.players())));
        MenuText.text(bindings, "worlds_icon", ctx -> world(ctx, entry -> environmentIcon(entry.environment())));
    }

    private static void registerStackPlaceholders(MenuBindings bindings) {
        MenuText.text(
                bindings, "entry_type", ctx -> stack(ctx, item -> item.getType().name()));
        MenuText.text(bindings, "entry_amount", ctx -> stack(ctx, item -> String.valueOf(item.getAmount())));
    }

    private static <T> List<T> snapshot(Scheduler scheduler, Supplier<List<T>> supplier) {
        if (scheduler.onGlobalThread()) {
            return supplier.get();
        }
        AtomicReference<List<T>> holder = new AtomicReference<>(List.of());
        CountDownLatch done = new CountDownLatch(1);
        scheduler.onGlobal(() -> {
            holder.set(supplier.get());
            done.countDown();
        });
        return awaitSnapshot(done, holder);
    }

    private static List<ItemStack> selfStorage(
            Scheduler scheduler, PlayerRef viewer, Function<Player, Inventory> pick) {
        if (scheduler.ownsEntity(viewer)) {
            return readStacks(viewer, pick);
        }
        AtomicReference<List<ItemStack>> holder = new AtomicReference<>(List.of());
        CountDownLatch done = new CountDownLatch(1);
        scheduler.onEntity(
                viewer,
                () -> {
                    holder.set(readStacks(viewer, pick));
                    done.countDown();
                },
                done::countDown);
        return awaitSnapshot(done, holder);
    }

    private static <T> List<T> awaitSnapshot(CountDownLatch done, AtomicReference<List<T>> holder) {
        try {
            if (!done.await(SNAPSHOT_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                return List.of();
            }
            return Objects.requireNonNullElse(holder.get(), List.of());
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            return List.of();
        }
    }

    private static List<ItemStack> readStacks(PlayerRef viewer, Function<Player, Inventory> pick) {
        Player player = Bukkit.getPlayer(viewer.uuid());
        if (player == null) {
            return List.of();
        }
        List<ItemStack> stacks = new ArrayList<>();
        for (ItemStack item : pick.apply(player).getContents()) {
            if (item != null && !item.getType().isAir()) {
                stacks.add(item.clone());
            }
        }
        return stacks;
    }

    private static List<OnlinePlayerEntry> onlinePlayers(PlayerRef viewerRef) {
        Player viewer = Bukkit.getPlayer(viewerRef.uuid());
        List<OnlinePlayerEntry> entries = new ArrayList<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (viewer != null && !viewer.canSee(player)) {
                continue;
            }
            entries.add(new OnlinePlayerEntry(
                    player.getName(),
                    player.getUniqueId(),
                    player.getWorld().getName(),
                    player.getPing(),
                    player.getGameMode().name()));
        }
        return entries;
    }

    private static List<WorldEntry> loadedWorlds() {
        List<WorldEntry> entries = new ArrayList<>();
        for (World world : Bukkit.getWorlds()) {
            entries.add(new WorldEntry(
                    world.getName(),
                    world.getEnvironment().name(),
                    world.getPlayers().size(),
                    true));
        }
        return entries;
    }

    private static String online(MenuContext ctx, Function<OnlinePlayerEntry, String> field) {
        return ctx.entry()
                .filter(OnlinePlayerEntry.class::isInstance)
                .map(OnlinePlayerEntry.class::cast)
                .map(field)
                .orElse("");
    }

    private static String world(MenuContext ctx, Function<WorldEntry, String> field) {
        return ctx.entry()
                .filter(WorldEntry.class::isInstance)
                .map(WorldEntry.class::cast)
                .map(field)
                .orElse("");
    }

    private static String stack(MenuContext ctx, Function<ItemStack, String> field) {
        return ctx.entry()
                .filter(ItemStack.class::isInstance)
                .map(ItemStack.class::cast)
                .map(field)
                .orElse("");
    }

    static String environmentIcon(String environment) {
        return switch (environment) {
            case "NETHER" -> "NETHERRACK";
            case "THE_END" -> "END_STONE";
            default -> "GRASS_BLOCK";
        };
    }

    public record OnlinePlayerEntry(String name, UUID uuid, String world, int ping, String gameMode) {

        public OnlinePlayerEntry {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(uuid, "uuid");
            Objects.requireNonNull(world, "world");
            Objects.requireNonNull(gameMode, "gameMode");
        }
    }

    public record WorldEntry(String name, String environment, int players, boolean loaded) {

        public WorldEntry {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(environment, "environment");
        }
    }
}
