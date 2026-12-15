package com.uxplima.uxmessentials.shared.adapter.inbound.gui;

import java.util.Objects;
import java.util.Optional;
import java.util.function.BooleanSupplier;

import org.bukkit.Material;
import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;

import com.uxplima.uxmlib.menu.property.EditableProperty;
import com.uxplima.uxmlib.menu.property.PropertyClick;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class StateIcon implements EditableProperty {

    private final EditableProperty setting;
    private final BooleanSupplier on;
    private final Material onIcon;
    private final Material offIcon;

    private StateIcon(EditableProperty setting, BooleanSupplier on, Material onIcon, Material offIcon) {
        this.setting = Objects.requireNonNull(setting, "setting");
        this.on = Objects.requireNonNull(on, "on");
        this.onIcon = Objects.requireNonNull(onIcon, "onIcon");
        this.offIcon = Objects.requireNonNull(offIcon, "offIcon");
    }

    public static EditableProperty of(EditableProperty setting, BooleanSupplier on, Material onIcon, Material offIcon) {
        return new StateIcon(setting, on, onIcon, offIcon);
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
        return setting.drawnValue(viewer);
    }

    @Override
    public String action() {
        return setting.action();
    }

    @Override
    public Material icon() {
        return on.getAsBoolean() ? onIcon : offIcon;
    }

    @Override
    public void onClick(PropertyClick click) {
        setting.onClick(click);
    }
}
