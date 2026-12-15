package com.uxplima.uxmessentials.custommenus.adapter.inbound.listener;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.Material;

import org.jspecify.annotations.Nullable;

public record OpenerSpec(String menu, Item item, int slot, GiveOnJoin giveOnJoin) {

    public OpenerSpec {
        menu = Objects.requireNonNull(menu, "menu").strip();
        if (menu.isBlank()) {
            throw new IllegalArgumentException("menu opener menu id must not be blank");
        }
        Objects.requireNonNull(item, "item");
        Objects.requireNonNull(giveOnJoin, "giveOnJoin");
    }

    public record Item(Material material, String name, List<String> lore) {
        public Item {
            Objects.requireNonNull(material, "material");
            if (material.isAir()) {
                throw new IllegalArgumentException("opener item material must not be air");
            }
            Objects.requireNonNull(name, "name");
            lore = List.copyOf(Objects.requireNonNull(lore, "lore"));
        }
    }

    public enum GiveOnJoin {
        NEVER,
        FIRST,
        ALWAYS;

        public static Optional<GiveOnJoin> parse(@Nullable String raw) {
            if (raw == null) {
                return Optional.empty();
            }
            return switch (raw.strip().toLowerCase(Locale.ROOT)) {
                case "never", "no", "off", "none" -> Optional.of(NEVER);
                case "first", "first-join", "firstjoin", "once" -> Optional.of(FIRST);
                case "always", "every", "each", "join" -> Optional.of(ALWAYS);
                default -> Optional.empty();
            };
        }
    }
}
