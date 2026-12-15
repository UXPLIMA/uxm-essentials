package com.uxplima.uxmessentials.moderation.adapter.inbound.gui;

import java.nio.file.Path;
import java.time.Clock;
import java.util.Objects;

import org.bukkit.Material;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.moderation.adapter.ModerationServices;
import com.uxplima.uxmessentials.moderation.application.port.ModerationRepository;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiLayouts;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiText;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.menu.EntityEditorLayout;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ModerationGuiViews {

    private final ModerationActiveMenu list;
    private final ModerationHistoryMenu historyMenu;

    private ModerationGuiViews(ModerationActiveMenu list, ModerationHistoryMenu historyMenu) {
        this.list = list;
        this.historyMenu = historyMenu;
    }

    public static ModerationGuiViews create(
            GuiText guiText,
            Scheduler scheduler,
            ModerationServices services,
            ModerationRepository repository,
            PlayerLookup players,
            Messages messages,
            ModerationHistoryMenu historyMenu,
            Clock clock,
            GuiLayouts layouts,
            Menus menus,
            MenuBindings menuBindings,
            Path dataFolder,
            Logger log) {
        Objects.requireNonNull(guiText, "guiText");
        Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(services, "services");
        Objects.requireNonNull(repository, "repository");
        Objects.requireNonNull(players, "players");
        Objects.requireNonNull(messages, "messages");
        Objects.requireNonNull(historyMenu, "historyMenu");
        Objects.requireNonNull(clock, "clock");
        Objects.requireNonNull(layouts, "layouts");
        Objects.requireNonNull(menus, "menus");
        Objects.requireNonNull(menuBindings, "menuBindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");

        EntityEditorLayout detailLayout =
                layouts.loadEntityEditor("moderation", "punishment-detail", detailCodeDefault());

        PunishmentRevoker revoker = (actor, target, kind) -> {
            switch (kind) {
                case BAN -> services.unban().unban(actor, target);
                case MUTE -> services.unmute().unmute(actor, target);
                case JAIL -> services.unjail().unjail(actor, target);
            }
        };

        ModerationActiveMenu[] listHolder = new ModerationActiveMenu[1];
        PunishmentDetailView detail = new PunishmentDetailView(
                menus,
                guiText,
                scheduler,
                revoker,
                clock,
                detailLayout,
                (player, viewer) -> listHolder[0].open(player),
                (player, punishment) -> historyMenu.open(player, punishment.target()));

        ModerationActiveMenu list =
                new ModerationActiveMenu(menus, scheduler, repository, players, messages, clock, detail);
        list.register(menuBindings, dataFolder, log);
        listHolder[0] = list;
        return new ModerationGuiViews(list, historyMenu);
    }

    public void open(Player player, PlayerRef viewer) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(viewer, "viewer");
        list.open(player);
    }

    public void openHistory(Player player, PlayerRef viewer, PlayerRef target) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(target, "target");
        historyMenu.open(player, target.uuid());
    }

    private static EntityEditorLayout detailCodeDefault() {
        return new EntityEditorLayout(
                3,
                java.util.List.of(10, 11, 12, 13, 14, 16),
                22,
                java.util.OptionalInt.of(26),
                Material.FEATHER,
                Material.LAVA_BUCKET,
                Material.GRAY_STAINED_GLASS_PANE);
    }
}
