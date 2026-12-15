package com.uxplima.uxmessentials.warps.adapter.inbound.gui;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.bukkit.Material;

import com.uxplima.uxmessentials.shared.adapter.outbound.config.ConfigurateConfigStore;
import com.uxplima.uxmessentials.shared.application.port.ConfigStore;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class WarpPresets {

    static final String SECTION = "selector-presets";

    private static final String BUNDLED = "modules/warps/config.conf";
    private static final String ENGLISH = "en";

    private final List<Preset> particles;
    private final List<Preset> sounds;

    private WarpPresets(List<Preset> particles, List<Preset> sounds) {
        this.particles = List.copyOf(particles);
        this.sounds = List.copyOf(sounds);
    }

    public static WarpPresets read(ConfigStore config, WarpPresets shipped, Logger log) {
        Objects.requireNonNull(config, "config");
        Objects.requireNonNull(shipped, "shipped");
        Objects.requireNonNull(log, "log");
        List<String> kinds = config.getKeys(SECTION);
        return new WarpPresets(
                kinds.contains("particles") ? list(config, "particles", log) : shipped.particles,
                kinds.contains("sounds") ? list(config, "sounds", log) : shipped.sounds);
    }

    public static WarpPresets bundled(Logger log) {
        Objects.requireNonNull(log, "log");
        ConfigStore shipped = ConfigurateConfigStore.bundled(BUNDLED, log);
        return new WarpPresets(list(shipped, "particles", log), list(shipped, "sounds", log));
    }

    public List<Preset> particles() {
        return particles;
    }

    public List<Preset> sounds() {
        return sounds;
    }

    private static List<Preset> list(ConfigStore config, String kind, Logger log) {
        String base = SECTION + "." + kind;
        List<Preset> presets = new ArrayList<>();
        int count = config.getListSize(base);
        for (int index = 0; index < count; index++) {
            String at = base + "." + index;
            String effect = config.getString(at + ".effect", "").strip();
            Material icon = Material.matchMaterial(config.getString(at + ".icon", ""));
            if (effect.isEmpty() || icon == null || !icon.isItem()) {
                log.warn(
                        "warps: {} entry {} needs an effect and an item icon, so the picker leaves it out",
                        base,
                        index + 1);
                continue;
            }
            Name name = name(config, at + ".name");
            presets.add(new Preset(effect, icon, name.byLanguage(), name.line()));
        }
        return presets;
    }

    record Name(Map<String, String> byLanguage, String line) {}

    static Name name(ConfigStore config, String path) {
        Map<String, String> names = new LinkedHashMap<>();
        for (String language : config.getKeys(path)) {
            names.put(language, config.getString(path + "." + language, ""));
        }
        String written = names.isEmpty() ? config.getString(path, "").strip() : "";
        String line = written.startsWith("@") ? written.substring(1) : "";
        if (line.isEmpty() && !written.isEmpty()) {
            names.put(ENGLISH, written);
        }
        return new Name(Map.copyOf(names), line);
    }

    public record Preset(String effect, Material icon, Map<String, String> names, String line) {

        public Preset {
            Objects.requireNonNull(effect, "effect");
            Objects.requireNonNull(icon, "icon");
            Objects.requireNonNull(line, "line");
            names = Map.copyOf(names);
        }

        public Preset(String effect, Material icon, Map<String, String> names) {
            this(effect, icon, names, "");
        }

        public boolean namedByLine() {
            return !line.isEmpty();
        }

        public String nameIn(String language) {
            Objects.requireNonNull(language, "language");
            String own = names.get(language);
            if (own != null && !own.isBlank()) {
                return own;
            }
            String english = names.get(ENGLISH);
            return english != null && !english.isBlank() ? english : effect;
        }
    }
}
