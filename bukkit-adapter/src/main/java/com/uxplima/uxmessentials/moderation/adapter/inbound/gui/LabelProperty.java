package com.uxplima.uxmessentials.moderation.adapter.inbound.gui;

import java.util.Objects;
import java.util.function.Function;

import org.bukkit.Material;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmlib.menu.property.EditableProperty;
import com.uxplima.uxmlib.menu.property.PropertyClick;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class LabelProperty implements EditableProperty {

    private final MessageKey label;
    private final Material icon;
    private final Function<PlayerRef, String> value;

    public LabelProperty(MessageKey label, Material icon, Function<PlayerRef, String> value) {
        this.label = Objects.requireNonNull(label, "label");
        this.icon = Objects.requireNonNull(icon, "icon");
        this.value = Objects.requireNonNull(value, "value");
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
        return value.apply(BukkitRefs.toRef(viewer));
    }

    @Override
    public void onClick(PropertyClick context) {
        Objects.requireNonNull(context, "context");
    }
}
