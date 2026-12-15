package com.uxplima.uxmessentials.moderation.adapter.inbound.gui;

import java.util.Objects;
import java.util.function.BiConsumer;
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
public final class ModerationActionProperty implements EditableProperty {

    private final MessageKey label;
    private final Material icon;
    private final Function<PlayerRef, String> valueHint;
    private final BiConsumer<Player, Runnable> handler;

    public ModerationActionProperty(
            MessageKey label,
            Material icon,
            Function<PlayerRef, String> valueHint,
            BiConsumer<Player, Runnable> handler) {
        this.label = Objects.requireNonNull(label, "label");
        this.icon = Objects.requireNonNull(icon, "icon");
        this.valueHint = Objects.requireNonNull(valueHint, "valueHint");
        this.handler = Objects.requireNonNull(handler, "handler");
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
        return valueHint.apply(BukkitRefs.toRef(viewer));
    }

    @Override
    public void onClick(PropertyClick context) {
        Objects.requireNonNull(context, "context");
        handler.accept(context.viewer(), context.reopen());
    }
}
