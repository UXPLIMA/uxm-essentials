package com.uxplima.uxmessentials.shared.adapter.outbound.style;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import net.kyori.adventure.text.format.TextColor;

import com.uxplima.uxmessentials.shared.display.ShippedColours;
import com.uxplima.uxmlib.text.style.Theme;
import org.jspecify.annotations.NullMarked;
import org.spongepowered.configurate.CommentedConfigurationNode;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.hocon.HoconConfigurationLoader;
import org.spongepowered.configurate.serialize.SerializationException;

@NullMarked
public final class ThemeFile {

    private static final String FOLDER = "uxmTheme";

    private static final String FILE = "theme.conf";

    private static final String TITLE_GLYPH = "\u25C6";

    private static final String SEPARATOR_GLYPH = "▶";

    private static final List<String> MONEY_CATEGORIES = List.of("economy", "bank", "loan", "trade", "vault");

    public static String titleGlyph() {
        return TITLE_GLYPH;
    }

    private static final Map<String, String> SHIPPED_COLOURS = shippedColours();

    private static final List<String> WHEEL =
            List.of("#ff2d55", "#ff9f0a", "#ffe500", "#2bf5a0", "#00e5ff", "#3d7bff", "#a259ff", "#ff4fd8");

    private static final Map<String, String> MEANING_TO = Map.of(
            "bad", "#ff6a00",
            "good", "#00c853",
            "money", "#ff9f0a",
            "warn", "#ff5e3a");

    private ThemeFile() {}

    public static Path shared(Path dataFolder) {
        Objects.requireNonNull(dataFolder, "dataFolder");
        Path plugins = dataFolder.toAbsolutePath().getParent();
        Path root = plugins != null ? plugins : dataFolder;
        return root.resolve(FOLDER).resolve(FILE);
    }

    public static Theme read(Path dataFolder) {
        Objects.requireNonNull(dataFolder, "dataFolder");
        try {
            ConfigurationNode merged = node(dataFolder.resolve(FILE));
            merged.mergeFrom(node(shared(dataFolder)));
            merged.mergeFrom(shippedLook());
            return complete(merged);
        } catch (ConfigurateException unreadable) {
            throw new IllegalStateException(
                    "cannot read " + shared(dataFolder) + ": " + unreadable.getMessage(), unreadable);
        }
    }

    public static Theme theme(Path dataFolder) {
        Objects.requireNonNull(dataFolder, "dataFolder");
        try {
            ConfigurationNode merged = node(dataFolder.resolve(FILE));
            merged.mergeFrom(node(shared(dataFolder)));
            merged.mergeFrom(shippedLook());
            return complete(merged);
        } catch (ConfigurateException unreadable) {
            return shippedTheme();
        }
    }

    public static Theme shippedTheme() {
        try {
            return complete(shippedLook());
        } catch (SerializationException impossible) {
            throw new IllegalStateException("cannot complete the shipped look", impossible);
        }
    }

    private static Theme complete(ConfigurationNode merged) throws SerializationException {
        Theme first = Theme.from(merged);
        for (Map.Entry<String, String> meaning : MEANING_TO.entrySet()) {
            TextColor to = Objects.requireNonNull(TextColor.fromHexString(meaning.getValue()), meaning.getKey());
            ramp(merged, meaning.getKey(), first.colour(meaning.getKey()), to);
        }
        return Theme.from(merged);
    }

    private static void ramp(ConfigurationNode merged, String name, TextColor from, TextColor to)
            throws SerializationException {
        ConfigurationNode gradient = merged.node("gradients", name);
        if (gradient.virtual() || gradient.empty()) {
            gradient.setList(String.class, List.of(from.asHexString(), to.asHexString()));
        }
    }

    private static ConfigurationNode shippedLook() {
        CommentedConfigurationNode root = CommentedConfigurationNode.root();
        try {
            for (Map.Entry<String, String> role : SHIPPED_COLOURS.entrySet()) {
                root.node("roles", role.getKey()).set(role.getValue());
            }
            root.node("wheel").setList(String.class, WHEEL);
            root.node("glyphs", "title").set(TITLE_GLYPH);
            root.node("glyphs", "separator").set(SEPARATOR_GLYPH);
            for (String money : MONEY_CATEGORIES) {
                root.node("prefix", "categories", money).set("good");
            }
            root.node("label-small-caps").set("whole");
        } catch (SerializationException impossible) {
            throw new IllegalStateException("cannot write the shipped look", impossible);
        }
        return root;
    }

    private static ConfigurationNode node(Path file) throws ConfigurateException {
        if (!Files.isRegularFile(file)) {
            return CommentedConfigurationNode.root();
        }
        return HoconConfigurationLoader.builder().path(file).build().load();
    }

    private static Map<String, String> shippedColours() {
        return ShippedColours.roles();
    }
}
