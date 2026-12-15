package com.uxplima.uxmessentials.custommenus.adapter;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import org.bukkit.Material;

import com.uxplima.uxmessentials.custommenus.adapter.inbound.listener.OpenerSpec;
import com.uxplima.uxmessentials.custommenus.adapter.inbound.listener.OpenerSpec.GiveOnJoin;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import org.jspecify.annotations.Nullable;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.hocon.HoconConfigurationLoader;

public final class OpenerLoader {

    private final Logger log;

    public OpenerLoader(Logger log) {
        this.log = Objects.requireNonNull(log, "log");
    }

    public record OpenerConfig(List<OpenerSpec> openers, Optional<String> swapMenu) {
        public OpenerConfig {
            openers = List.copyOf(openers);
            Objects.requireNonNull(swapMenu, "swapMenu");
        }

        static OpenerConfig empty() {
            return new OpenerConfig(List.of(), Optional.empty());
        }
    }

    public List<OpenerSpec> loadFrom(Path openersFile, Set<String> knownMenus) {
        return loadConfig(openersFile, knownMenus).openers();
    }

    public OpenerConfig loadConfig(Path openersFile, Set<String> knownMenus) {
        Objects.requireNonNull(openersFile, "openersFile");
        Objects.requireNonNull(knownMenus, "knownMenus");
        if (!Files.isRegularFile(openersFile)) {
            return OpenerConfig.empty();
        }
        try {
            ConfigurationNode root =
                    HoconConfigurationLoader.builder().path(openersFile).build().load();
            List<OpenerSpec> openers = new ArrayList<>();
            for (ConfigurationNode entry : root.node("openers").childrenList()) {
                parseOne(entry, knownMenus).ifPresent(openers::add);
            }
            log.info("loaded {} menu openers", openers.size());
            return new OpenerConfig(openers, parseSwapMenu(root, knownMenus));
        } catch (RuntimeException | java.io.IOException invalid) {
            log.warn("could not read menu openers from {} : {}", openersFile, String.valueOf(invalid.getMessage()));
            return OpenerConfig.empty();
        }
    }

    private Optional<String> parseSwapMenu(ConfigurationNode root, Set<String> knownMenus) {
        String menu = root.node("swap-offhand-menu").getString("").strip();
        if (menu.isBlank()) {
            return Optional.empty();
        }
        if (!knownMenus.contains(menu)) {
            log.warn("swap-offhand-menu names an unknown menu {}; ignoring it", menu);
            return Optional.empty();
        }
        return Optional.of(menu);
    }

    private Optional<OpenerSpec> parseOne(ConfigurationNode entry, Set<String> knownMenus) {
        String menu = entry.node("menu").getString("").strip();
        if (menu.isBlank()) {
            log.warn("skipped a menu opener with no menu id");
            return Optional.empty();
        }
        if (!knownMenus.contains(menu)) {
            log.warn("skipped menu opener for unknown menu {}", menu);
            return Optional.empty();
        }
        ConfigurationNode itemNode = entry.node("item");
        String materialToken = itemNode.node("material").getString("");
        Material material = Material.matchMaterial(materialToken);
        if (material == null || material.isAir()) {
            log.warn("skipped menu opener for {} : unknown material '{}'", menu, materialToken);
            return Optional.empty();
        }
        OpenerSpec.Item item =
                new OpenerSpec.Item(material, itemNode.node("name").getString(""), stringList(itemNode.node("lore")));
        int slot = entry.node("slot").getInt(-1);
        return Optional.of(new OpenerSpec(menu, item, slot, giveOnJoin(entry.node("give-on-join"), menu)));
    }

    private GiveOnJoin giveOnJoin(ConfigurationNode node, String menu) {
        String token = node.getString("never");
        return GiveOnJoin.parse(token).orElseGet(() -> {
            log.warn("menu opener for {} has unknown give-on-join '{}'; treating it as never", menu, token);
            return GiveOnJoin.NEVER;
        });
    }

    private static List<String> stringList(ConfigurationNode node) {
        if (node.virtual() || node.isNull()) {
            return List.of();
        }
        try {
            @Nullable List<String> values = node.getList(String.class);
            return values == null ? List.of() : List.copyOf(values);
        } catch (org.spongepowered.configurate.serialize.SerializationException malformed) {
            return List.of();
        }
    }
}
