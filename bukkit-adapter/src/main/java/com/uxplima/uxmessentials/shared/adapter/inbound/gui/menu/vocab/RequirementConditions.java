package com.uxplima.uxmessentials.shared.adapter.inbound.gui.menu.vocab;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.function.BiPredicate;
import java.util.regex.Pattern;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import com.google.common.base.Splitter;
import com.uxplima.uxmessentials.shared.adapter.outbound.currency.Currencies;
import com.uxplima.uxmessentials.shared.adapter.outbound.meta.PlayerMeta;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import org.jspecify.annotations.Nullable;

public final class RequirementConditions {

    private static final Splitter WHITESPACE = Splitter.on(Pattern.compile("\\s+"));

    private RequirementConditions() {}

    public static void register(MenuBindings bindings, Currencies currencies, PlayerMeta playerMeta, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(currencies, "currencies");
        Objects.requireNonNull(playerMeta, "playerMeta");
        Objects.requireNonNull(log, "log");
        bindings.condition("has-money", closed("has-money", log, (ctx, args) -> hasMoney(ctx, args, currencies)));
        bindings.condition("has-exp", closed("has-exp", log, RequirementConditions::hasExp));
        bindings.condition("has-level", closed("has-level", log, RequirementConditions::hasLevel));
        bindings.condition("has-item", closed("has-item", log, RequirementConditions::hasItem));
        bindings.condition("has-meta", closed("has-meta", log, (ctx, args) -> hasMeta(ctx, args, playerMeta)));
        bindings.condition("has-empty-slots", closed("has-empty-slots", log, RequirementConditions::hasEmptySlots));
        bindings.condition("check-inventory", closed("check-inventory", log, RequirementConditions::checkInventory));
    }

    private static BiPredicate<MenuContext, Map<String, String>> closed(
            String condition, Logger log, BiPredicate<MenuContext, Map<String, String>> body) {
        return (ctx, args) -> {
            try {
                return body.test(ctx, args);
            } catch (RuntimeException failure) {
                log.warn("event=menu_requirement_failed condition={} value={}", condition, value(args));
                return false;
            }
        };
    }

    private static boolean hasMoney(MenuContext ctx, Map<String, String> args, Currencies currencies) {
        Player player = viewer(ctx);
        if (player == null) {
            return false;
        }
        return EconomyActions.MoneyArg.parse(value(args))
                .map(arg -> currencies.resolve(arg.currency()).has(player.getUniqueId(), arg.amount()))
                .orElse(false);
    }

    private static boolean hasExp(MenuContext ctx, Map<String, String> args) {
        Player player = viewer(ctx);
        OptionalInt amount = parseInt(value(args));
        return player != null && amount.isPresent() && player.getTotalExperience() >= amount.getAsInt();
    }

    private static boolean hasLevel(MenuContext ctx, Map<String, String> args) {
        Player player = viewer(ctx);
        OptionalInt amount = parseInt(value(args));
        return player != null && amount.isPresent() && player.getLevel() >= amount.getAsInt();
    }

    private static boolean hasItem(MenuContext ctx, Map<String, String> args) {
        Player player = viewer(ctx);
        ItemMatch match = ItemMatch.parse(value(args));
        if (player == null || match == null) {
            return false;
        }
        Material material = Material.matchMaterial(match.materialToken());
        if (material == null) {
            return false;
        }
        int have = 0;
        for (ItemStack stack : player.getInventory().getStorageContents()) {
            if (stack == null || stack.getType() != material) {
                continue;
            }
            if (match.name() != null && !displayNameEquals(stack, match.name())) {
                continue;
            }
            have += stack.getAmount();
        }
        return have >= match.amount();
    }

    private static boolean hasMeta(MenuContext ctx, Map<String, String> args, PlayerMeta playerMeta) {
        Player player = viewer(ctx);
        if (player == null) {
            return false;
        }
        String raw = value(args).strip();
        if (raw.isEmpty()) {
            return false;
        }
        String[] parts = raw.split("\\s+", 2);
        String key = parts[0];
        if (parts.length == 1) {
            return playerMeta.has(player, key);
        }
        return playerMeta.get(player, key).map(parts[1]::equals).orElse(false);
    }

    private static boolean hasEmptySlots(MenuContext ctx, Map<String, String> args) {
        Player player = viewer(ctx);
        OptionalInt count = parseInt(value(args));
        if (player == null || count.isEmpty()) {
            return false;
        }
        int empty = 0;
        for (ItemStack stack : player.getInventory().getStorageContents()) {
            if (stack == null || stack.getType() == Material.AIR) {
                empty++;
            }
        }
        return empty >= count.getAsInt();
    }

    private static boolean checkInventory(MenuContext ctx, Map<String, String> args) {
        Player player = viewer(ctx);
        if (player == null) {
            return false;
        }
        List<String> parts = WHITESPACE.splitToList(value(args).strip());
        if (parts.size() < 2) {
            return false;
        }
        OptionalInt slot = parseInt(parts.get(0));
        Material material = Material.matchMaterial(parts.get(1));
        if (slot.isEmpty() || material == null) {
            return false;
        }
        PlayerInventory inventory = player.getInventory();
        int index = slot.getAsInt();
        if (index < 0 || index >= inventory.getSize()) {
            return false;
        }
        ItemStack stack = inventory.getItem(index);
        return stack != null && stack.getType() == material;
    }

    private static @Nullable Player viewer(MenuContext ctx) {
        return Bukkit.getPlayer(ctx.viewer().getUniqueId());
    }

    private static String value(Map<String, String> args) {
        return args.getOrDefault("value", "");
    }

    private static boolean displayNameEquals(ItemStack stack, String expected) {
        ItemMeta meta = stack.getItemMeta();
        if (meta == null || !meta.hasDisplayName()) {
            return false;
        }
        Component name = meta.displayName();
        return name != null
                && PlainTextComponentSerializer.plainText().serialize(name).equals(expected);
    }

    private static OptionalInt parseInt(String token) {
        try {
            return OptionalInt.of(Integer.parseInt(token.strip()));
        } catch (NumberFormatException notANumber) {
            return OptionalInt.empty();
        }
    }

    public record ItemMatch(
            String materialToken, int amount, @Nullable String name) {

        public ItemMatch {
            Objects.requireNonNull(materialToken, "materialToken");
        }

        public static @Nullable ItemMatch parse(String value) {
            Objects.requireNonNull(value, "value");
            String work = value.strip();
            String name = null;
            int marker = work.indexOf("name:");
            if (marker >= 0) {
                String candidate = work.substring(marker + "name:".length()).strip();
                name = candidate.isEmpty() ? null : candidate;
                work = work.substring(0, marker).strip();
            }
            if (work.isEmpty()) {
                return null;
            }
            List<String> parts = WHITESPACE.splitToList(work);
            int amount = parts.size() > 1 ? parseInt(parts.get(1)).orElse(1) : 1;
            return new ItemMatch(parts.get(0), Math.max(1, amount), name);
        }
    }
}
