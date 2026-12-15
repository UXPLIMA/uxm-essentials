package com.uxplima.uxmessentials.poses.adapter.inbound.gui;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.bukkit.Material;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.poses.application.PoseSessions;
import com.uxplima.uxmessentials.poses.application.TogglePlayerSit;
import com.uxplima.uxmessentials.poses.application.port.PlayerSitPreferences;
import com.uxplima.uxmessentials.poses.domain.PosesMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.EditorLayoutDefaults;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiLayouts;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiText;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.HubTrail;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.SettingsPanelView;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.menu.EntityEditorLayout;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.property.ActionProperty;
import com.uxplima.uxmlib.menu.property.EditableProperty;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PosesSettingsView {

    private static final String MODULE = "poses";
    private static final String LAYOUT = "poses-settings";

    private final SettingsPanelView panel;

    public PosesSettingsView(
            GuiText guiText,
            Scheduler scheduler,
            GuiLayouts guiLayouts,
            Messages messages,
            Menus menus,
            PoseSessions sessions,
            PlayerSitPreferences preferences,
            TogglePlayerSit togglePlayerSit,
            HubTrail trail) {
        Objects.requireNonNull(trail, "trail");
        Objects.requireNonNull(guiText, "guiText");
        Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(guiLayouts, "guiLayouts");
        Objects.requireNonNull(messages, "messages");
        Objects.requireNonNull(menus, "menus");
        Objects.requireNonNull(sessions, "sessions");
        Objects.requireNonNull(preferences, "preferences");
        Objects.requireNonNull(togglePlayerSit, "togglePlayerSit");
        EntityEditorLayout layout =
                guiLayouts.loadEntityEditor(MODULE, LAYOUT, EditorLayoutDefaults.backOnly(List.of(11, 15), 22));
        this.panel = SettingsPanelView.builder()
                .guiText(guiText)
                .menus(menus)
                .layout(layout)
                .hubEntry(trail, "poses")
                .title(PosesMessageKey.POSES_GUI_TITLE)
                .settings(viewer -> settings(messages, sessions, preferences, togglePlayerSit))
                .build();
    }

    public void open(Player player, PlayerRef viewer) {
        panel.open(player, viewer);
    }

    private static List<EditableProperty> settings(
            Messages messages,
            PoseSessions sessions,
            PlayerSitPreferences preferences,
            TogglePlayerSit togglePlayerSit) {
        return List.of(
                new ActionProperty(
                        PosesMessageKey.POSES_GUI_STATUS.key(),
                        Material.ARMOR_STAND,
                        who -> onOff(messages, BukkitRefs.toRef(who), sessions.isPosing(BukkitRefs.toRef(who))),
                        (player, reopen) -> reopen.run()),
                new ActionProperty(
                        PosesMessageKey.POSES_GUI_PLAYERSIT.key(),
                        Material.SADDLE,
                        who -> onOff(messages, BukkitRefs.toRef(who), preferences.allowsSitting(BukkitRefs.toRef(who))),
                        (player, reopen) -> flipPlayerSit(togglePlayerSit, player, reopen)));
    }

    private static void flipPlayerSit(TogglePlayerSit togglePlayerSit, Player player, Runnable reopen) {
        togglePlayerSit.toggle(BukkitRefs.toRef(player));
        reopen.run();
    }

    private static String onOff(Messages messages, PlayerRef viewer, boolean on) {
        return messages.resolve(
                viewer, on ? PosesMessageKey.POSES_GUI_VALUE_ON : PosesMessageKey.POSES_GUI_VALUE_OFF, Map.of());
    }
}
