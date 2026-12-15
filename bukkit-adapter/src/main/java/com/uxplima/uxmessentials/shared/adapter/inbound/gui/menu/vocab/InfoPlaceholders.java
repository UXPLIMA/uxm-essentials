package com.uxplima.uxmessentials.shared.adapter.inbound.gui.menu.vocab;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Statistic;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class InfoPlaceholders {

    private static final String STAT_PREFIX = "stat_";

    private static final DateTimeFormatter SERVER_DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.ROOT);

    private static final DateTimeFormatter SERVER_TIME = DateTimeFormatter.ofPattern("HH:mm:ss", Locale.ROOT);

    private static final long TICKS_PER_DAY = 24_000L;

    private InfoPlaceholders() {}

    public static void register(MenuBindings bindings) {
        Objects.requireNonNull(bindings, "bindings");
        MenuText.text(
                bindings,
                "server_date",
                ctx -> LocalDate.now(ZoneId.systemDefault()).format(SERVER_DATE));
        MenuText.text(
                bindings,
                "server_time",
                ctx -> LocalTime.now(ZoneId.systemDefault()).format(SERVER_TIME));
        MenuText.text(bindings, "world_time", InfoPlaceholders::worldTime);
        MenuText.text(bindings, "world_time_formatted", InfoPlaceholders::worldTimeFormatted);
        MenuText.text(bindings, "world_day", InfoPlaceholders::worldDay);
        MenuText.text(bindings, "empty_slots", InfoPlaceholders::emptySlots);
        MenuText.text(bindings, "used_slots", InfoPlaceholders::usedSlots);
        MenuText.text(bindings, "held_item", InfoPlaceholders::heldItem);
        MenuText.text(bindings, "held_amount", InfoPlaceholders::heldAmount);
        MenuText.textFallback(bindings, STAT_PREFIX, InfoPlaceholders::statValue);
    }

    private static String worldTime(MenuContext ctx) {
        Player player = online(ctx);
        return player == null ? "" : String.valueOf(player.getWorld().getTime());
    }

    private static String worldTimeFormatted(MenuContext ctx) {
        Player player = online(ctx);
        return player == null ? "" : worldClock(player.getWorld().getTime());
    }

    private static String worldDay(MenuContext ctx) {
        Player player = online(ctx);
        return player == null ? "" : String.valueOf(player.getWorld().getFullTime() / TICKS_PER_DAY);
    }

    private static String emptySlots(MenuContext ctx) {
        Player player = online(ctx);
        return player == null
                ? ""
                : String.valueOf(countEmpty(player.getInventory().getStorageContents()));
    }

    private static String usedSlots(MenuContext ctx) {
        Player player = online(ctx);
        if (player == null) {
            return "";
        }
        ItemStack[] storage = player.getInventory().getStorageContents();
        return String.valueOf(storage.length - countEmpty(storage));
    }

    private static String heldItem(MenuContext ctx) {
        Player player = online(ctx);
        if (player == null) {
            return "";
        }
        ItemStack held = player.getInventory().getItemInMainHand();
        return held.getType() == Material.AIR ? "" : held.getType().name();
    }

    private static String heldAmount(MenuContext ctx) {
        Player player = online(ctx);
        if (player == null) {
            return "";
        }
        ItemStack held = player.getInventory().getItemInMainHand();
        return held.getType() == Material.AIR ? "0" : String.valueOf(held.getAmount());
    }

    private static String statValue(String id, MenuContext ctx) {
        Optional<Statistic> statistic = parseStatistic(id.substring(STAT_PREFIX.length()));
        if (statistic.isEmpty()) {
            return "";
        }
        Player player = online(ctx);
        if (player == null) {
            return "";
        }
        try {
            return String.valueOf(player.getStatistic(statistic.get()));
        } catch (IllegalArgumentException | IllegalStateException needsSubParameter) {
            return "";
        }
    }

    private static Optional<Statistic> parseStatistic(String name) {
        try {
            return Optional.of(Statistic.valueOf(name));
        } catch (IllegalArgumentException unknown) {
            return Optional.empty();
        }
    }

    private static int countEmpty(ItemStack[] storage) {
        int empty = 0;
        for (ItemStack stack : storage) {
            if (stack == null || stack.getType() == Material.AIR) {
                empty++;
            }
        }
        return empty;
    }

    public static String worldClock(long ticks) {
        long hour = (ticks / 1000 + 6) % 24;
        long minute = (ticks % 1000) * 60 / 1000;
        return pad2(hour) + ":" + pad2(minute);
    }

    private static String pad2(long value) {
        return value < 10 ? "0" + value : Long.toString(value);
    }

    @Nullable private static Player online(MenuContext ctx) {
        return Bukkit.getPlayer(ctx.viewer().getUniqueId());
    }
}
