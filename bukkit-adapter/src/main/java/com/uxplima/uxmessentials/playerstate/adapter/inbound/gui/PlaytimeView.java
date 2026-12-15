package com.uxplima.uxmessentials.playerstate.adapter.inbound.gui;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.bukkit.Material;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.playerstate.application.ShowPlaytime;
import com.uxplima.uxmessentials.playerstate.domain.PlayerstateMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.EditorLayoutDefaults;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiLayouts;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiText;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.HubTrail;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.SettingsPanelView;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmlib.menu.EntityEditorLayout;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.property.EditableProperty;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PlaytimeView {

    private static final String MODULE = "playerstate";
    private static final String PANEL_LAYOUT = "playtime-panel";

    private static final List<Row> ROWS = List.of(
            new Row(PlayerstateMessageKey.PLAYTIME_GUI_TODAY, Material.CLOCK, "today_active", "today_afk"),
            new Row(PlayerstateMessageKey.PLAYTIME_GUI_WEEK, Material.COMPASS, "week_active", "week_afk"),
            new Row(PlayerstateMessageKey.PLAYTIME_GUI_MONTH, Material.MAP, "month_active", "month_afk"),
            new Row(PlayerstateMessageKey.PLAYTIME_GUI_TOTAL, Material.BOOK, "total_active", "total_afk"),
            new Row(PlayerstateMessageKey.PLAYTIME_GUI_LIFETIME, Material.NETHER_STAR, "lifetime", null));

    private final GuiText guiText;
    private final Scheduler scheduler;
    private final Messages messages;
    private final ShowPlaytime showPlaytime;
    private final Menus menus;
    private final EntityEditorLayout layout;
    private final HubTrail trail;

    public PlaytimeView(
            GuiText guiText,
            Scheduler scheduler,
            GuiLayouts guiLayouts,
            Messages messages,
            ShowPlaytime showPlaytime,
            Menus menus,
            HubTrail trail) {
        this.trail = Objects.requireNonNull(trail, "trail");
        this.guiText = Objects.requireNonNull(guiText, "guiText");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.showPlaytime = Objects.requireNonNull(showPlaytime, "showPlaytime");
        this.menus = Objects.requireNonNull(menus, "menus");
        Objects.requireNonNull(guiLayouts, "guiLayouts");
        this.layout = guiLayouts.loadEntityEditor(
                MODULE, PANEL_LAYOUT, EditorLayoutDefaults.backOnly(List.of(11, 12, 13, 14, 15), 22));
    }

    public void open(Player player, PlayerRef viewer, PlayerRef subject) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(subject, "subject");
        scheduler.async(() -> {
            Map<String, String> breakdown = showPlaytime.breakdown(subject);
            panel(viewer, subject, breakdown).open(player, viewer);
        });
    }

    private SettingsPanelView panel(PlayerRef viewer, PlayerRef subject, Map<String, String> breakdown) {
        MessageKey title = viewer.equals(subject)
                ? PlayerstateMessageKey.PLAYTIME_GUI_TITLE
                : PlayerstateMessageKey.PLAYTIME_GUI_TITLE_OTHER;
        return SettingsPanelView.builder()
                .guiText(guiText)
                .menus(menus)
                .layout(layout)
                .hubEntry(trail, "playerstate-playtime")
                .title(title)
                .settings(who -> rows(breakdown))
                .build();
    }

    private List<EditableProperty> rows(Map<String, String> breakdown) {
        return ROWS.stream()
                .map(row -> (EditableProperty) new PlaytimeRowProperty(messages, row, breakdown))
                .toList();
    }

    record Row(
            MessageKey label,
            Material icon,
            String activeKey,
            @org.jspecify.annotations.Nullable String afkKey) {
        Row {
            Objects.requireNonNull(label, "label");
            Objects.requireNonNull(icon, "icon");
            Objects.requireNonNull(activeKey, "activeKey");
        }
    }
}
