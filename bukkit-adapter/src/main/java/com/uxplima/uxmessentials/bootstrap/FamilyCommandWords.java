package com.uxplima.uxmessentials.bootstrap;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import org.bukkit.plugin.PluginManager;

import org.jspecify.annotations.NullMarked;

@NullMarked
public final class FamilyCommandWords {

    private static final Map<String, String> OWNED = ownedWords();

    private FamilyCommandWords() {}

    public static Map<String, String> reservedOn(PluginManager plugins) {
        Objects.requireNonNull(plugins, "plugins");
        Map<String, String> reserved = new LinkedHashMap<>();
        OWNED.forEach((word, owner) -> {
            if (plugins.getPlugin(owner) != null) {
                reserved.put(word, owner);
            }
        });
        return Map.copyOf(reserved);
    }

    private static Map<String, String> ownedWords() {
        Map<String, String> owned = new LinkedHashMap<>();
        owned.put("backup", "uxmBackup");
        owned.put("glow", "uxmGlow");
        owned.put("jump", "uxmParkour");
        owned.put("lang", "uxmLang");
        owned.put("motd", "uxmMOTD");
        owned.put("sell", "uxmShop");
        owned.put("worth", "uxmShop");
        return Map.copyOf(owned);
    }
}
