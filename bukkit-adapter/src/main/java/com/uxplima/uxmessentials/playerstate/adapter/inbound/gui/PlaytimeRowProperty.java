package com.uxplima.uxmessentials.playerstate.adapter.inbound.gui;

import java.util.Map;
import java.util.Objects;

import org.bukkit.Material;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.playerstate.domain.PlayerstateMessageKey;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmlib.menu.property.EditableProperty;
import com.uxplima.uxmlib.menu.property.PropertyClick;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class PlaytimeRowProperty implements EditableProperty {

    private final Messages messages;
    private final PlaytimeView.Row row;
    private final Map<String, String> breakdown;

    PlaytimeRowProperty(Messages messages, PlaytimeView.Row row, Map<String, String> breakdown) {
        this.messages = Objects.requireNonNull(messages, "messages");
        this.row = Objects.requireNonNull(row, "row");
        this.breakdown = Map.copyOf(Objects.requireNonNull(breakdown, "breakdown"));
    }

    @Override
    public String label() {
        return row.label().key();
    }

    @Override
    public Material icon() {
        return row.icon();
    }

    @Override
    public String valueLore(Player viewer) {
        Objects.requireNonNull(viewer, "viewer");
        String active = breakdown.getOrDefault(row.activeKey(), "");
        String afk = row.afkKey() == null ? "" : breakdown.getOrDefault(row.afkKey(), "");
        return messages.resolve(
                BukkitRefs.toRef(viewer),
                row.afkKey() == null
                        ? PlayerstateMessageKey.PLAYTIME_GUI_LIFETIME_VALUE
                        : PlayerstateMessageKey.PLAYTIME_GUI_ROW_VALUE,
                Map.of("active", active, "afk", afk));
    }

    @Override
    public void onClick(PropertyClick context) {
        Objects.requireNonNull(context, "context");
    }
}
