package com.uxplima.uxmessentials.teleport.adapter.inbound.gui;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.bukkit.Material;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.adapter.inbound.gui.EditorLayoutDefaults;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiLayouts;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiText;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.HubTrail;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.SettingsPanelView;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.StateIcon;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.teleport.application.port.TeleportFlags;
import com.uxplima.uxmessentials.teleport.domain.TeleportMessageKey;
import com.uxplima.uxmlib.menu.EntityEditorLayout;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.property.EditableProperty;
import com.uxplima.uxmlib.menu.property.ToggleProperty;
import com.uxplima.uxmlib.scheduler.Scheduler;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class TeleportSettingsView {

    private static final String MODULE = "teleport";
    private static final String LAYOUT = "teleport-settings";

    private final SettingsPanelView panel;

    public TeleportSettingsView(
            GuiText guiText,
            Scheduler scheduler,
            GuiLayouts guiLayouts,
            Messages messages,
            TeleportFlags flags,
            Menus menus,
            HubTrail trail) {
        Objects.requireNonNull(trail, "trail");
        Objects.requireNonNull(guiText, "guiText");
        Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(guiLayouts, "guiLayouts");
        Objects.requireNonNull(messages, "messages");
        Objects.requireNonNull(flags, "flags");
        Objects.requireNonNull(menus, "menus");
        EntityEditorLayout layout =
                guiLayouts.loadEntityEditor(MODULE, LAYOUT, EditorLayoutDefaults.backOnly(List.of(11, 15), 22));
        this.panel = SettingsPanelView.builder()
                .guiText(guiText)
                .menus(menus)
                .layout(layout)
                .hubEntry(trail, "teleport")
                .title(TeleportMessageKey.GUI_SETTINGS_TITLE)
                .settings(viewer -> settings(messages, scheduler, flags, viewer))
                .build();
    }

    public void open(Player player, PlayerRef viewer) {
        panel.open(player, viewer);
    }

    private static List<EditableProperty> settings(
            Messages messages, Scheduler scheduler, TeleportFlags flags, PlayerRef viewer) {
        return List.of(
                ToggleProperty.ofBoolean(
                        TeleportMessageKey.GUI_SETTINGS_ACCEPT.key(),
                        Material.ENDER_PEARL,
                        () -> flags.acceptsRequests(viewer),
                        (who, on) -> onOff(messages, BukkitRefs.toRef(who), on),
                        on -> flags.setAcceptsRequests(viewer, on),
                        scheduler),
                StateIcon.of(
                        ToggleProperty.ofBoolean(
                                TeleportMessageKey.GUI_SETTINGS_AUTO_ACCEPT.key(),
                                Material.LIME_DYE,
                                () -> flags.autoAccepts(viewer),
                                (who, on) -> onOff(messages, BukkitRefs.toRef(who), on),
                                on -> {
                                    if (flags.autoAccepts(viewer) != on) {
                                        flags.toggleAutoAccepts(viewer);
                                    }
                                },
                                scheduler),
                        () -> flags.autoAccepts(viewer),
                        Material.LIME_DYE,
                        Material.GRAY_DYE));
    }

    private static String onOff(Messages messages, PlayerRef viewer, boolean on) {
        return messages.resolve(
                viewer,
                on ? TeleportMessageKey.GUI_SETTINGS_VALUE_ON : TeleportMessageKey.GUI_SETTINGS_VALUE_OFF,
                Map.of());
    }
}
