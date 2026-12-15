package com.uxplima.uxmessentials.migration.convert.fancyholograms.parse;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import com.uxplima.uxmessentials.migration.convert.decentholograms.parse.DhHologram;
import com.uxplima.uxmessentials.migration.convert.essentialsx.parse.YamlSource;
import org.jspecify.annotations.NullMarked;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.serialize.SerializationException;

@NullMarked
public final class FhHologramParser {

    private static final int SUPPORTED_VERSION = 2;

    public List<DhHologram> parse(Path file) throws IOException {
        return parse(YamlSource.load(file));
    }

    public List<DhHologram> parse(Reader reader) throws IOException {
        return parse(YamlSource.load(reader));
    }

    private List<DhHologram> parse(ConfigurationNode root) throws SerializationException {
        if (root.node("version").getInt(1) != SUPPORTED_VERSION) {
            return List.of();
        }
        List<DhHologram> parsed = new ArrayList<>();
        for (var entry : root.node("holograms").childrenMap().entrySet()) {
            parsed.add(read(String.valueOf(entry.getKey()), entry.getValue()));
        }
        return parsed;
    }

    private static DhHologram read(String name, ConfigurationNode section) throws SerializationException {
        ConfigurationNode location = section.node("location");
        String world = location.node("world").getString("world");
        double x = location.node("x").getDouble();
        double y = location.node("y").getDouble();
        double z = location.node("z").getDouble();
        return new DhHologram(name, world, x, y, z, textLines(section));
    }

    private static List<String> textLines(ConfigurationNode section) throws SerializationException {
        List<String> text = section.node("text").getList(String.class);
        return text == null ? List.of() : text;
    }
}
