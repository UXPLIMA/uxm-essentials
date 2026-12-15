package com.uxplima.uxmessentials.custommenus.adapter.inbound.gui;

import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Supplier;

import org.bukkit.Material;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmlib.menu.property.EditableProperty;
import com.uxplima.uxmlib.menu.property.PropertyClick;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class MenuLockedProperty implements EditableProperty {

    private final MessageKey label;
    private final Material icon;
    private final Supplier<String> value;
    private final BiFunction<Player, String, String> lockedLore;
    private final Consumer<Player> onRefused;

    MenuLockedProperty(
            MessageKey label,
            Material icon,
            Supplier<String> value,
            BiFunction<Player, String, String> lockedLore,
            Consumer<Player> onRefused) {
        this.label = Objects.requireNonNull(label, "label");
        this.icon = Objects.requireNonNull(icon, "icon");
        this.value = Objects.requireNonNull(value, "value");
        this.lockedLore = Objects.requireNonNull(lockedLore, "lockedLore");
        this.onRefused = Objects.requireNonNull(onRefused, "onRefused");
    }

    @Override
    public String label() {
        return label.key();
    }

    @Override
    public Material icon() {
        return icon;
    }

    @Override
    public String valueLore(Player viewer) {
        Objects.requireNonNull(viewer, "viewer");
        return lockedLore.apply(viewer, value.get());
    }

    @Override
    public void onClick(PropertyClick click) {
        Objects.requireNonNull(click, "click");
        onRefused.accept(click.viewer());
        click.reopen().run();
    }
}
