package com.uxplima.uxmessentials.migration.convert.decentholograms.parse;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import com.uxplima.uxmessentials.migration.convert.essentialsx.parse.YamlSource;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.spongepowered.configurate.ConfigurationNode;

@NullMarked
public final class DhHologramParser {

    public @Nullable DhHologram parse(Path file) throws IOException {
        return parse(stem(file.getFileName().toString()), YamlSource.load(file));
    }

    public @Nullable DhHologram parse(String name, Reader reader) throws IOException {
        return parse(name, YamlSource.load(reader));
    }

    private @Nullable DhHologram parse(String name, ConfigurationNode root) {
        String location = root.node("location").getString();
        if (location == null || location.isBlank()) {
            return null;
        }
        String[] parts = location.replace(",", ".").split(":", -1);
        if (parts.length < 4) {
            return null;
        }
        Double x = parseDouble(parts[1]);
        Double y = parseDouble(parts[2]);
        Double z = parseDouble(parts[3]);
        if (x == null || y == null || z == null) {
            return null;
        }
        return new DhHologram(name, parts[0], x, y, z, lines(root));
    }

    private static List<String> lines(ConfigurationNode root) {
        List<String> contents = new ArrayList<>();
        ConfigurationNode pages = root.node("pages");
        List<? extends ConfigurationNode> pageList = pages.childrenList();
        if (!pageList.isEmpty()) {
            collectLines(pageList.get(0).node("lines"), contents);
            return contents;
        }
        collectLines(root.node("lines"), contents);
        return contents;
    }

    private static void collectLines(ConfigurationNode lines, List<String> out) {
        if (!lines.childrenList().isEmpty()) {
            for (ConfigurationNode line : lines.childrenList()) {
                addContent(line, out);
            }
        } else if (!lines.childrenMap().isEmpty()) {
            for (ConfigurationNode line : lines.childrenMap().values()) {
                addContent(line, out);
            }
        }
    }

    private static void addContent(ConfigurationNode line, List<String> out) {
        String content = line.isMap() ? line.node("content").getString() : line.getString();
        if (content != null) {
            out.add(content);
        }
    }

    private static @Nullable Double parseDouble(String raw) {
        try {
            double value = Double.parseDouble(raw.trim());
            return Double.isFinite(value) ? value : null;
        } catch (NumberFormatException notADouble) {
            return null;
        }
    }

    private static String stem(String fileName) {
        return fileName.endsWith(".yml") ? fileName.substring(0, fileName.length() - 4) : fileName;
    }
}
