package com.uxplima.uxmessentials.scoreboard.adapter.inbound.gui;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.bukkit.Material;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.scoreboard.application.ToggleScoreboard;
import com.uxplima.uxmessentials.scoreboard.application.port.ScoreboardVisibilityStore;
import com.uxplima.uxmessentials.scoreboard.domain.ScoreboardMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.EditorLayoutDefaults;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiLayouts;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiText;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.HubTrail;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.SettingsPanelView;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.menu.EntityEditorLayout;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.property.EditableProperty;
import com.uxplima.uxmlib.menu.property.ToggleProperty;
import com.uxplima.uxmlib.scheduler.Scheduler;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ScoreboardSettingsView {

    private static final String MODULE = "scoreboard";
    private static final String PANEL_LAYOUT = "scoreboard-settings";
    private static final int VISIBILITY_SLOT = 13;

    private final SettingsPanelView panel;

    public ScoreboardSettingsView(
            GuiText guiText,
            Scheduler scheduler,
            GuiLayouts guiLayouts,
            Messages messages,
            ScoreboardVisibilityStore visibility,
            ToggleScoreboard toggle,
            Menus menus,
            HubTrail trail) {
        Objects.requireNonNull(trail, "trail");
        Objects.requireNonNull(guiText, "guiText");
        Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(guiLayouts, "guiLayouts");
        Objects.requireNonNull(messages, "messages");
        Objects.requireNonNull(visibility, "visibility");
        Objects.requireNonNull(toggle, "toggle");
        Objects.requireNonNull(menus, "menus");

        EntityEditorLayout layout = guiLayouts.loadEntityEditor(
                MODULE, PANEL_LAYOUT, EditorLayoutDefaults.backOnly(List.of(VISIBILITY_SLOT), 22));
        this.panel = SettingsPanelView.builder()
                .guiText(guiText)
                .menus(menus)
                .layout(layout)
                .hubEntry(trail, "scoreboard")
                .title(ScoreboardMessageKey.GUI_TITLE)
                .settings(viewer -> buttons(scheduler, messages, visibility, toggle, viewer))
                .build();
    }

    public void open(Player player, PlayerRef viewer) {
        panel.open(player, Objects.requireNonNull(viewer, "viewer"));
    }

    SettingsPanelView panel() {
        return panel;
    }

    private List<EditableProperty> buttons(
            Scheduler scheduler,
            Messages messages,
            ScoreboardVisibilityStore visibility,
            ToggleScoreboard toggle,
            PlayerRef viewer) {
        ToggleProperty<Boolean> show = ToggleProperty.ofBoolean(
                ScoreboardMessageKey.GUI_VISIBILITY.key(),
                Material.PAINTING,
                () -> !visibility.hidden(viewer),
                (who, shown) -> shownState(messages, BukkitRefs.toRef(who), shown),
                shown -> {
                    if (!visibility.hidden(viewer) != shown) {
                        toggle.toggle(viewer);
                    }
                },
                scheduler);
        return List.of(show);
    }

    private static String shownState(Messages messages, PlayerRef viewer, boolean shown) {
        return messages.resolve(
                viewer, shown ? ScoreboardMessageKey.GUI_VALUE_SHOWN : ScoreboardMessageKey.GUI_VALUE_HIDDEN, Map.of());
    }
}
