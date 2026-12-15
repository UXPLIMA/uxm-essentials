package com.uxplima.uxmessentials.survival.adapter.inbound.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Predicate;

import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.adapter.inbound.gui.EditorLayoutDefaults;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiLayouts;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiText;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.HubTrail;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.SettingsPanelView;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.permission.ContentPermissions;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Permissions;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmessentials.survival.adapter.outbound.PdcSurvivalToggles;
import com.uxplima.uxmessentials.survival.application.SurvivalConfig;
import com.uxplima.uxmessentials.survival.domain.SurvivalMessageKey;
import com.uxplima.uxmlib.menu.EntityEditorLayout;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.property.ActionProperty;
import com.uxplima.uxmlib.menu.property.EditableProperty;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class SurvivalSettingsView {

    private static final String MODULE = "survival";
    private static final String LAYOUT = "survival-settings";

    private static final List<Integer> SLOTS = List.of(10, 11, 12, 13, 14, 15, 16);

    private final SettingsPanelView panel;
    private final Server server;
    private final Messages messages;
    private final Permissions permissions;
    private final List<Mechanic> mechanics;

    public SurvivalSettingsView(
            GuiText guiText,
            Scheduler scheduler,
            GuiLayouts guiLayouts,
            Messages messages,
            Permissions permissions,
            Menus menus,
            Server server,
            PdcSurvivalToggles toggles,
            SurvivalConfig config,
            HubTrail trail) {
        Objects.requireNonNull(trail, "trail");
        Objects.requireNonNull(guiText, "guiText");
        Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(guiLayouts, "guiLayouts");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        Objects.requireNonNull(menus, "menus");
        this.server = Objects.requireNonNull(server, "server");
        Objects.requireNonNull(toggles, "toggles");
        this.mechanics = mechanics(Objects.requireNonNull(config, "config"), toggles);
        EntityEditorLayout layout =
                guiLayouts.loadEntityEditor(MODULE, LAYOUT, EditorLayoutDefaults.backOnly(SLOTS, 22));
        this.panel = SettingsPanelView.builder()
                .guiText(guiText)
                .menus(menus)
                .layout(layout)
                .hubEntry(trail, "survival")
                .title(SurvivalMessageKey.SURVIVAL_GUI_TITLE)
                .settings(this::settings)
                .build();
    }

    public void open(Player player, PlayerRef viewer) {
        panel.open(player, viewer);
    }

    private List<EditableProperty> settings(PlayerRef viewer) {
        List<EditableProperty> properties = new ArrayList<>(mechanics.size());
        for (Mechanic mechanic : mechanics) {
            if (mechanic.enabled() && permissions.has(viewer, mechanic.togglePermission())) {
                properties.add(new ActionProperty(
                        mechanic.label().key(),
                        mechanic.icon(),
                        who -> onOff(BukkitRefs.toRef(who), activeFor(BukkitRefs.toRef(who), mechanic)),
                        (player, reopen) -> flip(mechanic, player, reopen)));
            }
        }
        return List.copyOf(properties);
    }

    private static void flip(Mechanic mechanic, Player player, Runnable reopen) {
        mechanic.flip().accept(player);
        reopen.run();
    }

    private boolean activeFor(PlayerRef who, Mechanic mechanic) {
        Player player = server.getPlayer(who.uuid());
        return player == null || mechanic.active().test(player);
    }

    private String onOff(PlayerRef viewer, boolean on) {
        return messages.resolve(
                viewer,
                on ? SurvivalMessageKey.SURVIVAL_GUI_VALUE_ON : SurvivalMessageKey.SURVIVAL_GUI_VALUE_OFF,
                Map.of());
    }

    private static List<Mechanic> mechanics(SurvivalConfig config, PdcSurvivalToggles toggles) {
        return List.of(
                new Mechanic(
                        SurvivalMessageKey.SURVIVAL_GUI_TREEFELLER,
                        Material.OAK_LOG,
                        ContentPermissions.SURVIVAL_TREEFELLER_TOGGLE,
                        config.treeFeller().enabled(),
                        p -> toggles.treeFellerActive(p, true),
                        p -> toggles.toggleTreeFeller(p, true)),
                new Mechanic(
                        SurvivalMessageKey.SURVIVAL_GUI_VEINMINER,
                        Material.IRON_ORE,
                        ContentPermissions.SURVIVAL_VEINMINER_TOGGLE,
                        config.veinminer().enabled(),
                        p -> toggles.veinminerActive(p, true),
                        p -> toggles.toggleVeinminer(p, true)),
                new Mechanic(
                        SurvivalMessageKey.SURVIVAL_GUI_FARMPROTECT,
                        Material.FARMLAND,
                        ContentPermissions.SURVIVAL_FARMPROTECT_TOGGLE,
                        config.farmProtect().enabled(),
                        p -> toggles.farmProtectActive(p, true),
                        p -> toggles.toggleFarmProtect(p, true)),
                new Mechanic(
                        SurvivalMessageKey.SURVIVAL_GUI_AUTOPICKUP,
                        Material.HOPPER,
                        ContentPermissions.SURVIVAL_AUTOPICKUP_TOGGLE,
                        config.autoPickup().enabled(),
                        p -> toggles.autoPickupActive(p, true),
                        p -> toggles.toggleAutoPickup(p, true)),
                new Mechanic(
                        SurvivalMessageKey.SURVIVAL_GUI_AUTOSMELT,
                        Material.FURNACE,
                        ContentPermissions.SURVIVAL_AUTOSMELT_TOGGLE,
                        config.autoSmelt().enabled(),
                        p -> toggles.autoSmeltActive(p, true),
                        p -> toggles.toggleAutoSmelt(p, true)),
                new Mechanic(
                        SurvivalMessageKey.SURVIVAL_GUI_AUTOSELL,
                        Material.GOLD_INGOT,
                        ContentPermissions.SURVIVAL_AUTOSELL_TOGGLE,
                        config.autoSell().enabled(),
                        p -> toggles.autoSellActive(p, false),
                        p -> toggles.toggleAutoSell(p, false)),
                new Mechanic(
                        SurvivalMessageKey.SURVIVAL_GUI_AUTOTOOL,
                        Material.DIAMOND_PICKAXE,
                        ContentPermissions.SURVIVAL_AUTOTOOL_TOGGLE,
                        config.autoTool().enabled(),
                        p -> toggles.autoToolActive(p, true),
                        p -> toggles.toggleAutoTool(p, true)));
    }

    private record Mechanic(
            MessageKey label,
            Material icon,
            String togglePermission,
            boolean enabled,
            Predicate<Player> active,
            Consumer<Player> flip) {}
}
