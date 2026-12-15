package com.uxplima.uxmessentials.migration.convert.essentialsx.parse;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.jspecify.annotations.NullMarked;
import org.spongepowered.configurate.ConfigurationNode;

@NullMarked
public final class KitsParser {

    public List<EssXKit> parse(java.nio.file.Path file) throws IOException {
        return parse(YamlSource.load(file));
    }

    public List<EssXKit> parse(Reader reader) throws IOException {
        return parse(YamlSource.load(reader));
    }

    private List<EssXKit> parse(ConfigurationNode root) {
        List<EssXKit> kits = new ArrayList<>();
        for (Map.Entry<Object, ? extends ConfigurationNode> entry :
                root.node("kits").childrenMap().entrySet()) {
            kits.add(readKit(String.valueOf(entry.getKey()), entry.getValue()));
        }
        return kits;
    }

    public EssXKit parseSingle(String name, Reader reader) throws IOException {
        return readKit(name, YamlSource.load(reader));
    }

    private EssXKit readKit(String name, ConfigurationNode body) {
        long delay = body.node("delay").getLong(0L);
        List<String> items = new ArrayList<>();
        for (ConfigurationNode item : body.node("items").childrenList()) {
            String line = item.getString();
            if (line != null && !line.isBlank()) {
                items.add(line.strip());
            }
        }
        return new EssXKit(name, delay, items);
    }
}
