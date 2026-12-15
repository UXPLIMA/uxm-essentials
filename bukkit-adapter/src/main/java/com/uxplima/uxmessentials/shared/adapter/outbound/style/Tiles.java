package com.uxplima.uxmessentials.shared.adapter.outbound.style;

import java.util.List;
import java.util.Objects;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import org.jspecify.annotations.NullMarked;

@NullMarked
public final class Tiles {

    private Tiles() {}

    public static Component blankName() {
        return com.uxplima.uxmlib.gui.style.Tiles.blankName();
    }

    public static List<Component> titled(Component name, List<Component> lore, int position) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(lore, "lore");
        if (com.uxplima.uxmlib.gui.style.Tiles.isUntitled(name, lore)) {
            return lore;
        }
        return com.uxplima.uxmlib.gui.style.Tiles.titled(StyleTags.theme(), name, lore, position);
    }

    public static List<Component> titled(Component name, List<Component> lore) {
        return titled(name, lore, positionOf(name));
    }

    public static Component titled(Component name, Component lore, int position) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(lore, "lore");
        if (isBlank(name)) {
            return lore;
        }
        return com.uxplima.uxmlib.gui.style.Tiles.titled(StyleTags.theme(), name, lore, position);
    }

    public static Component titled(Component name, Component lore) {
        return titled(name, lore, positionOf(name));
    }

    public static boolean isBlank(Component name) {
        return com.uxplima.uxmlib.gui.style.Tiles.isBlank(name);
    }

    private static int positionOf(Component name) {
        return PlainTextComponentSerializer.plainText().serialize(name).hashCode();
    }
}
