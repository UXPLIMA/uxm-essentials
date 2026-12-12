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

/**
 * A setting that says what it is: its button draws its own lore line, {@code <label>-lore}, in place of the one line
 * an editor shares between every button it draws.
 *
 * <p>A settings panel used to give every button the same words ("one of your own settings, as it stands now") and
 * leave the player to guess from the name alone what accepting teleport requests or auto-smelt does. Each setting
 * now has a line of its own beside its name in the catalogue, written in the same shape the shared line had: the
 * breadcrumb, the {@code ✎} description, the {@code ≡} current value as {@code {value}}, and the {@code →} click
 * line where the button does something.
 *
 * <p>Everything else is the wrapped property's: its name, icon, value and click. A value the property painted
 * (a list's entries) goes into the line as its words.
 */
@NullMarked
public final class DescribedSetting implements EditableProperty {

    /** What a setting's own lore line is called: its label's key with this after it. */
    public static final String LORE_SUFFIX = "-lore";

    private final EditableProperty setting;
    private final GuiText guiText;

    private DescribedSetting(EditableProperty setting, GuiText guiText) {
        this.setting = Objects.requireNonNull(setting, "setting");
        this.guiText = Objects.requireNonNull(guiText, "guiText");
    }

    /** {@code settings}, each drawing its own {@code <label>-lore} line. */
    public static List<EditableProperty> all(GuiText guiText, List<EditableProperty> settings) {
        Objects.requireNonNull(guiText, "guiText");
        return settings.stream()
                .<EditableProperty>map(setting -> new DescribedSetting(setting, guiText))
                .toList();
    }

    /** The catalogue key of the lore line a setting labelled {@code label} draws. */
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

    /**
     * The value as words: what the setting painted, read as text, or its plain value. A list paints its entries
     * ("hello, world") where its plain value is only how many there are, and the entries are what the player wants.
     *
     * <p>A setting that holds nothing reads as the word for none. A blank value would leave "current" with nothing
     * after it, which looks like a line that failed to load rather than a setting nobody filled in.
     */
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
