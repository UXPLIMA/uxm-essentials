package com.uxplima.uxmessentials.messaging.adapter.inbound.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.bukkit.Material;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.messaging.application.port.MessageToggleStore;
import com.uxplima.uxmessentials.messaging.application.port.SocialSpyStore;
import com.uxplima.uxmessentials.messaging.domain.MessagingMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.DescribedSetting;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.EditorLayoutDefaults;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiLayouts;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiText;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.HubTrail;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.permission.SocialPermissions;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Permissions;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.GuiMessageKey;
import com.uxplima.uxmlib.menu.EditorSpec;
import com.uxplima.uxmlib.menu.EntityEditorLayout;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.property.EditableProperty;
import com.uxplima.uxmlib.menu.property.ToggleProperty;
import com.uxplima.uxmlib.scheduler.Scheduler;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class MessagingSettingsView {

    private static final String MODULE = "messaging";
    private static final String LAYOUT = "messaging-settings";
    private static final String HUB_ENTRY = "messaging-settings";

    private static final String SOCIALSPY_PERMISSION = SocialPermissions.MSG_SOCIALSPY;

    private final GuiText guiText;
    private final Menus menus;
    private final EntityEditorLayout layout;
    private final Messages messages;
    private final MessageToggleStore toggles;
    private final SocialSpyStore socialSpy;
    private final Permissions permissions;
    private final Scheduler scheduler;
    private final EditorSpec spec;
    private final EditorSpec hubSpec;
    private final HubTrail hubTrail;

    public MessagingSettingsView(
            GuiText guiText,
            Scheduler scheduler,
            GuiLayouts guiLayouts,
            Messages messages,
            MessageToggleStore toggles,
            SocialSpyStore socialSpy,
            Permissions permissions,
            Menus menus,
            HubTrail hubTrail) {
        this.guiText = Objects.requireNonNull(guiText, "guiText");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(guiLayouts, "guiLayouts");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.toggles = Objects.requireNonNull(toggles, "toggles");
        this.socialSpy = Objects.requireNonNull(socialSpy, "socialSpy");
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.menus = Objects.requireNonNull(menus, "menus");
        this.layout = guiLayouts.loadEntityEditor(MODULE, LAYOUT, EditorLayoutDefaults.backOnly(List.of(11, 15), 22));
        this.hubTrail = Objects.requireNonNull(hubTrail, "hubTrail");
        this.spec = base().withoutBack().build();
        this.hubSpec = base().backName(GuiMessageKey.HUB_BACK.key())
                .onBack(hubTrail::back)
                .build();
    }

    public void open(Player player, PlayerRef viewer) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(viewer, "viewer");
        menus.openEditor(player, hubTrail.cameFrom(player.getUniqueId(), HUB_ENTRY) ? hubSpec : spec, viewer);
    }

    public java.util.Optional<EditableProperty> settingAt(int slot, PlayerRef viewer) {
        Objects.requireNonNull(viewer, "viewer");
        List<EditableProperty> props = settings(viewer);
        int index = layout.propertySlots().indexOf(slot);
        return index >= 0 && index < props.size()
                ? java.util.Optional.of(props.get(index))
                : java.util.Optional.empty();
    }

    private EditorSpec.Builder base() {
        return EditorSpec.builder()
                .layout(layout)
                .title((viewer, subject) ->
                        guiText.text(BukkitRefs.toRef(viewer), MessagingMessageKey.GUI_SETTINGS_TITLE))
                .valueLore("")
                .properties(subject -> settings((PlayerRef) Objects.requireNonNull(subject, "subject")));
    }

    private List<EditableProperty> settings(PlayerRef viewer) {
        return DescribedSetting.all(guiText, toggles(viewer));
    }

    private List<EditableProperty> toggles(PlayerRef viewer) {
        List<EditableProperty> properties = new ArrayList<>(2);
        properties.add(ToggleProperty.ofBoolean(
                MessagingMessageKey.GUI_SETTINGS_ACCEPT.key(),
                Material.WRITABLE_BOOK,
                () -> toggles.acceptsMessages(viewer),
                (who, on) -> onOff(BukkitRefs.toRef(who), on),
                on -> {
                    if (toggles.acceptsMessages(viewer) != on) {
                        toggles.toggle(viewer);
                    }
                },
                scheduler));
        if (permissions.has(viewer, SOCIALSPY_PERMISSION)) {
            properties.add(ToggleProperty.ofBoolean(
                    MessagingMessageKey.GUI_SETTINGS_SOCIALSPY.key(),
                    Material.ENDER_EYE,
                    () -> socialSpy.isSpying(viewer),
                    (who, on) -> onOff(BukkitRefs.toRef(who), on),
                    on -> {
                        if (socialSpy.isSpying(viewer) != on) {
                            socialSpy.toggle(viewer);
                        }
                    },
                    scheduler));
        }
        return List.copyOf(properties);
    }

    private String onOff(PlayerRef viewer, boolean on) {
        return messages.resolve(
                viewer,
                on ? MessagingMessageKey.GUI_SETTINGS_VALUE_ON : MessagingMessageKey.GUI_SETTINGS_VALUE_OFF,
                Map.of());
    }
}
