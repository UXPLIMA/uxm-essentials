package com.uxplima.uxmessentials.shared.adapter.inbound.gui;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.Material;
import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;
import com.uxplima.uxmlib.menu.property.EditableProperty;
import com.uxplima.uxmlib.menu.property.PropertyClick;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class DescribedSetting implements EditableProperty {

    public static final String LORE_SUFFIX = "-lore";

    private final EditableProperty setting;
    private final GuiText guiText;

    private DescribedSetting(EditableProperty setting, GuiText guiText) {
        this.setting = Objects.requireNonNull(setting, "setting");
        this.guiText = Objects.requireNonNull(guiText, "guiText");
    }

    public static List<EditableProperty> all(GuiText guiText, List<EditableProperty> settings) {
        Objects.requireNonNull(guiText, "guiText");
        return settings.stream()
                .<EditableProperty>map(setting -> new DescribedSetting(setting, guiText))
                .toList();
    }

    public static String loreKey(String label) {
        return label + LORE_SUFFIX;
    }

    @Override
    public String label() {
        return setting.label();
    }

    @Override
    public String valueLore(Player viewer) {
        return setting.valueLore(viewer);
    }

    @Override
    public Optional<Component> drawnValue(Player viewer) {
        return Optional.of(guiText.text(viewer, loreKey(setting.label()), Map.of("value", value(viewer))));
    }

    private String value(Player viewer) {
        String value = setting.drawnValue(viewer)
                .map(PlainTextComponentSerializer.plainText()::serialize)
                .orElseGet(() -> setting.valueLore(viewer));
        return value.isBlank() ? none(viewer) : value;
    }

    private String none(Player viewer) {
        return PlainTextComponentSerializer.plainText()
                .serialize(guiText.text(viewer, SharedMessageKey.EDITOR_VALUE_NONE.key(), Map.of()));
    }

    @Override
    public String action() {
        return setting.action();
    }

    @Override
    public Material icon() {
        return setting.icon();
    }

    @Override
    public void onClick(PropertyClick click) {
        setting.onClick(click);
    }
}
