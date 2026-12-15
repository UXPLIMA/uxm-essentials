package com.uxplima.uxmessentials.homes.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.homes.adapter.inbound.gui.HomeMenus.ActionMenuOpener;
import com.uxplima.uxmessentials.homes.application.InviteToHome;
import com.uxplima.uxmessentials.homes.application.ListHomeInvites;
import com.uxplima.uxmessentials.homes.application.UninviteFromHome;
import com.uxplima.uxmessentials.homes.domain.Home;
import com.uxplima.uxmessentials.homes.domain.HomesMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.NameMatch;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.gui.input.InputRequest;
import com.uxplima.uxmlib.gui.input.TextInput;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.menu.spec.MenuSpecs;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class HomeInvitesMenu {

    public static final String SPEC_ID = "home-invites";

    private static final String SPEC_RESOURCE = "modules/homes/gui/home-invites.conf";

    private static final String INVITE_ADD_INPUT_KEY = "home.invite-add";

    private final Menus menus;
    private final Scheduler scheduler;
    private final Messages messages;
    private final ListHomeInvites listInvites;
    private final InviteToHome inviteToHome;
    private final UninviteFromHome uninviteFromHome;
    private final PlayerLookup players;
    private final Notifier notifier;
    private final TextInput textInput;
    private final ActionMenuOpener actionMenu;

    public HomeInvitesMenu(
            Menus menus,
            Scheduler scheduler,
            Messages messages,
            ListHomeInvites listInvites,
            InviteToHome inviteToHome,
            UninviteFromHome uninviteFromHome,
            PlayerLookup players,
            Notifier notifier,
            TextInput textInput,
            ActionMenuOpener actionMenu) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.listInvites = Objects.requireNonNull(listInvites, "listInvites");
        this.inviteToHome = Objects.requireNonNull(inviteToHome, "inviteToHome");
        this.uninviteFromHome = Objects.requireNonNull(uninviteFromHome, "uninviteFromHome");
        this.players = Objects.requireNonNull(players, "players");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.textInput = Objects.requireNonNull(textInput, "textInput");
        this.actionMenu = Objects.requireNonNull(actionMenu, "actionMenu");
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        bindings.list("homes:invited-players", this::invited);
        MenuText.markup(bindings, "invited_player", this::name);
        MenuText.markup(bindings, "invited_player_lore", this::lore);
        bindings.action("homes:uninvite", this::revoke);
        bindings.action("homes:invite-add", this::promptAdd);
        bindings.action("homes:invites-back", this::back);
        menus.registerSpec(SPEC_ID, MenuSpecs.loadOrBundled(SPEC_RESOURCE, dataFolder, 6, EngineLog.of(log)));
    }

    public void open(Player viewer, Home home) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(home, "home");
        menus.open(viewer, SPEC_ID, home);
    }

    private List<InvitedEntry> invited(MenuContext ctx) {
        Home home = ctx.subject(Home.class);
        Set<UUID> invited = listInvites.of(home.owner(), home.slot());
        List<InvitedEntry> entries = new ArrayList<>();
        for (UUID uuid : invited) {
            String resolved = players.findByUuid(uuid).map(PlayerRef::name).orElse(uuid.toString());
            entries.add(new InvitedEntry(uuid, resolved));
        }
        entries.sort((a, b) -> a.name().compareToIgnoreCase(b.name()));
        if (entries.isEmpty()) {
            entries.add(new InvitedEntry(null, ""));
        }
        return entries;
    }

    private String name(MenuContext ctx) {
        InvitedEntry entry = ctx.entry(InvitedEntry.class);
        if (entry.uuid() == null) {
            return messages.resolve(BukkitRefs.toRef(ctx.viewer()), HomesMessageKey.HOME_INVITES_EMPTY_NAME, Map.of());
        }
        return messages.resolve(
                BukkitRefs.toRef(ctx.viewer()),
                HomesMessageKey.HOME_INVITES_ENTRY_NAME,
                Map.of("invited_player", entry.name()));
    }

    private String lore(MenuContext ctx) {
        InvitedEntry entry = ctx.entry(InvitedEntry.class);
        if (entry.uuid() == null) {
            return "";
        }
        return messages.resolve(BukkitRefs.toRef(ctx.viewer()), HomesMessageKey.HOME_INVITES_ENTRY_LORE, Map.of());
    }

    private void revoke(MenuActionContext ctx) {
        InvitedEntry entry = ctx.entry(InvitedEntry.class);
        UUID target = entry.uuid();
        if (target == null) {
            return;
        }
        Home home = ctx.subject(Home.class);
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        scheduler.async(() -> {
            uninviteFromHome.uninvite(home.owner(), home.slot(), new PlayerRef(target, entry.name()));
            scheduler.onEntity(viewer, () -> open(ctx.viewer(), home));
        });
    }

    private void promptAdd(MenuActionContext ctx) {
        Player player = ctx.player();
        Home home = ctx.subject(Home.class);
        player.closeInventory();
        textInput.prompt(
                player,
                InputRequest.of(INVITE_ADD_INPUT_KEY, HomesMessageKey.HOME_INVITES_ADD_PROMPT.key()),
                name -> addByName(ctx.viewer(), home, name),
                () -> open(ctx.viewer(), home));
    }

    public void addByName(Player viewer, Home home, String name) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(home, "home");
        Objects.requireNonNull(name, "name");
        String typed = name.strip();
        scheduler.async(() -> {
            NameMatch match = players.matchByName(typed);
            Optional<PlayerRef> resolved = match.player();
            if (resolved.isEmpty()) {
                scheduler.onEntity(BukkitRefs.toRef(viewer), () -> {
                    notifier.send(
                            BukkitRefs.toRef(viewer),
                            match.miss(HomesMessageKey.HOME_INVITES_UNKNOWN_PLAYER, Map.of("player", typed)));
                    open(viewer, home);
                });
                return;
            }
            inviteToHome.invite(home.owner(), home.slot(), resolved.get());
            scheduler.onEntity(BukkitRefs.toRef(viewer), () -> open(viewer, home));
        });
    }

    private void back(MenuActionContext ctx) {
        actionMenu.open(ctx.player(), BukkitRefs.toRef(ctx.viewer()), ctx.subject(Home.class));
    }

    public record InvitedEntry(@Nullable UUID uuid, String name) {

        public InvitedEntry {
            Objects.requireNonNull(name, "name");
        }
    }
}
