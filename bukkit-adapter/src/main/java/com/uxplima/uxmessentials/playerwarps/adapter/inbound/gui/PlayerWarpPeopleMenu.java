package com.uxplima.uxmessentials.playerwarps.adapter.inbound.gui;

import java.nio.file.Path;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiConsumer;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.playerwarps.application.ManageBans;
import com.uxplima.uxmessentials.playerwarps.application.ManageMembers;
import com.uxplima.uxmessentials.playerwarps.application.ManageWhitelist;
import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpRepository;
import com.uxplima.uxmessentials.playerwarps.application.port.WarpBanStore;
import com.uxplima.uxmessentials.playerwarps.application.port.WarpMemberStore;
import com.uxplima.uxmessentials.playerwarps.application.port.WarpWhitelistStore;
import com.uxplima.uxmessentials.playerwarps.domain.BanRecord;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarp;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpError;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpId;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpName;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerwarpsMessageKey;
import com.uxplima.uxmessentials.playerwarps.domain.WarpMember;
import com.uxplima.uxmessentials.playerwarps.domain.WarpRole;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.StyledText;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.NameMatch;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.menu.spec.MenuSpecs;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PlayerWarpPeopleMenu {

    private static final String PEOPLE_LIST = "playerwarps:people";

    private static final DateTimeFormatter BAN_UNTIL =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneOffset.UTC);

    private final Menus menus;
    private final Scheduler scheduler;
    private final PlayerWarpRepository repository;
    private final PlayerLookup players;
    private final WarpMemberStore memberStore;
    private final WarpWhitelistStore whitelistStore;
    private final WarpBanStore banStore;
    private final ManageMembers manageMembers;
    private final ManageWhitelist manageWhitelist;
    private final ManageBans manageBans;
    private final Messages messages;
    private final Notifier notifier;
    private final BiConsumer<Player, PlayerWarpName> openManage;

    public PlayerWarpPeopleMenu(
            Menus menus,
            Scheduler scheduler,
            PlayerWarpRepository repository,
            PlayerLookup players,
            WarpMemberStore memberStore,
            WarpWhitelistStore whitelistStore,
            WarpBanStore banStore,
            ManageMembers manageMembers,
            ManageWhitelist manageWhitelist,
            ManageBans manageBans,
            Messages messages,
            Notifier notifier,
            BiConsumer<Player, PlayerWarpName> openManage) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.players = Objects.requireNonNull(players, "players");
        this.memberStore = Objects.requireNonNull(memberStore, "memberStore");
        this.whitelistStore = Objects.requireNonNull(whitelistStore, "whitelistStore");
        this.banStore = Objects.requireNonNull(banStore, "banStore");
        this.manageMembers = Objects.requireNonNull(manageMembers, "manageMembers");
        this.manageWhitelist = Objects.requireNonNull(manageWhitelist, "manageWhitelist");
        this.manageBans = Objects.requireNonNull(manageBans, "manageBans");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.openManage = Objects.requireNonNull(openManage, "openManage");
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        bindings.list(PEOPLE_LIST, ctx -> subject(ctx).rows());
        MenuText.text(bindings, "pwarp_people_name", ctx -> row(ctx).name());
        MenuText.text(bindings, "pwarp_member_role", ctx -> row(ctx).role());
        MenuText.markup(bindings, "pwarp_ban_reason", ctx -> row(ctx).reason());
        MenuText.markup(bindings, "pwarp_ban_until", ctx -> row(ctx).until());
        bindings.action("playerwarps:members-remove", ctx -> remove(ctx, Kind.MEMBERS, manageMembers::removeMember));
        bindings.action(
                "playerwarps:whitelist-remove", ctx -> remove(ctx, Kind.WHITELIST, manageWhitelist::unwhitelist));
        bindings.action("playerwarps:bans-remove", ctx -> remove(ctx, Kind.BANS, manageBans::unban));
        bindings.action("pwarp-mem-addco", ctx -> add(ctx, Kind.MEMBERS, grant(WarpRole.CO_OWNER)));
        bindings.action("pwarp-mem-addmgr", ctx -> add(ctx, Kind.MEMBERS, grant(WarpRole.MANAGER)));
        bindings.action("pwarp-wl-add", ctx -> add(ctx, Kind.WHITELIST, manageWhitelist::whitelist));
        bindings.action("pwarp-ban-add", ctx -> add(ctx, Kind.BANS, this::banPermanent));
        bindings.action(
                "playerwarps:people-back",
                ctx -> openManage.accept(ctx.viewer(), subject(ctx).warp()));
        for (Kind kind : Kind.values()) {
            menus.registerSpec(
                    kind.specId(), MenuSpecs.loadOrBundled(kind.resource(), dataFolder, 6, EngineLog.of(log)));
        }
    }

    public void openMembers(Player viewer, PlayerWarpName name) {
        open(viewer, name, Kind.MEMBERS);
    }

    public void openWhitelist(Player viewer, PlayerWarpName name) {
        open(viewer, name, Kind.WHITELIST);
    }

    public void openBans(Player viewer, PlayerWarpName name) {
        open(viewer, name, Kind.BANS);
    }

    private void open(Player viewer, PlayerWarpName name, Kind kind) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(name, "name");
        scheduler.async(() -> {
            Optional<PlayerWarp> found = repository.findByName(name);
            if (found.isEmpty()) {
                notifier.send(
                        BukkitRefs.toRef(viewer), PlayerWarpError.NOT_FOUND.messageKey(), Map.of("warp", name.value()));
                return;
            }
            PlayerWarpId id = found.get().id().orElseThrow();
            List<PeopleRow> rows =
                    switch (kind) {
                        case MEMBERS -> memberRows(id);
                        case WHITELIST -> whitelistRows(id);
                        case BANS -> banRows(BukkitRefs.toRef(viewer), id);
                    };
            menus.open(viewer, kind.specId(), new PeopleView(name, rows));
        });
    }

    private List<PeopleRow> memberRows(PlayerWarpId id) {
        List<PeopleRow> rows = new ArrayList<>();
        for (WarpMember member : memberStore.list(id)) {
            rows.add(new PeopleRow(
                    member.player(), name(member.player()), member.role().name().toLowerCase(Locale.ROOT), "", ""));
        }
        return rows;
    }

    private List<PeopleRow> whitelistRows(PlayerWarpId id) {
        List<PeopleRow> rows = new ArrayList<>();
        for (UUID player : whitelistStore.list(id)) {
            rows.add(new PeopleRow(player, name(player), "", "", ""));
        }
        return rows;
    }

    private List<PeopleRow> banRows(PlayerRef viewer, PlayerWarpId id) {
        List<PeopleRow> rows = new ArrayList<>();
        for (BanRecord record : banStore.list(id)) {
            rows.add(new PeopleRow(
                    record.player(), name(record.player()), "", reason(viewer, record), until(viewer, record)));
        }
        return rows;
    }

    private String reason(PlayerRef viewer, BanRecord record) {
        return record.reason()
                .filter(text -> !text.isBlank())
                .map(StyledText::escape)
                .orElseGet(() -> messages.resolve(viewer, PlayerwarpsMessageKey.PWARP_GUI_BANS_NO_REASON, Map.of()));
    }

    private String until(PlayerRef viewer, BanRecord record) {
        return record.until()
                .map(BAN_UNTIL::format)
                .orElseGet(() -> messages.resolve(viewer, PlayerwarpsMessageKey.PWARP_GUI_BANS_PERMANENT, Map.of()));
    }

    private String name(UUID player) {
        return players.findByUuid(player).map(PlayerRef::name).orElseGet(player::toString);
    }

    private void remove(MenuActionContext ctx, Kind kind, PeopleVerb verb) {
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        PlayerWarpName warp = subject(ctx).warp();
        PeopleRow row = ctx.entry(PeopleRow.class);
        PlayerRef target = new PlayerRef(row.uuid(), row.name());
        scheduler.async(() -> {
            verb.apply(viewer, warp, target);
            open(ctx.viewer(), warp, kind);
        });
    }

    private void add(MenuActionContext ctx, Kind kind, PeopleVerb verb) {
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        PlayerWarpName warp = subject(ctx).warp();
        String typed = ctx.arg().strip();
        if (typed.isEmpty()) {
            open(ctx.viewer(), warp, kind);
            return;
        }
        scheduler.async(() -> {
            NameMatch match = players.matchByName(typed);
            Optional<PlayerRef> target = match.player();
            if (target.isEmpty()) {
                notifier.send(viewer, match.miss(PlayerwarpsMessageKey.PWARP_INVALID_NAME, Map.of("value", typed)));
                open(ctx.viewer(), warp, kind);
                return;
            }
            verb.apply(viewer, warp, target.get());
            open(ctx.viewer(), warp, kind);
        });
    }

    private PeopleVerb grant(WarpRole role) {
        return (actor, name, target) -> manageMembers.addMember(actor, name, target, role);
    }

    private void banPermanent(PlayerRef actor, PlayerWarpName name, PlayerRef target) {
        manageBans.ban(actor, name, target, Optional.empty(), Optional.empty());
    }

    private PeopleView subject(MenuContext ctx) {
        return ctx.subject(PeopleView.class);
    }

    private PeopleView subject(MenuActionContext ctx) {
        return ctx.subject(PeopleView.class);
    }

    private PeopleRow row(MenuContext ctx) {
        return ctx.entry(PeopleRow.class);
    }

    @FunctionalInterface
    private interface PeopleVerb {
        void apply(PlayerRef actor, PlayerWarpName name, PlayerRef target);
    }

    private enum Kind {
        MEMBERS("pwarp-members", "modules/playerwarps/gui/pwarp-members.conf"),
        WHITELIST("pwarp-whitelist", "modules/playerwarps/gui/pwarp-whitelist.conf"),
        BANS("pwarp-bans", "modules/playerwarps/gui/pwarp-bans.conf");

        private final String specId;
        private final String resource;

        Kind(String specId, String resource) {
            this.specId = specId;
            this.resource = resource;
        }

        String specId() {
            return specId;
        }

        String resource() {
            return resource;
        }
    }

    public record PeopleView(PlayerWarpName warp, List<PeopleRow> rows) {

        public PeopleView {
            Objects.requireNonNull(warp, "warp");
            rows = List.copyOf(Objects.requireNonNull(rows, "rows"));
        }
    }

    public record PeopleRow(UUID uuid, String name, String role, String reason, String until) {

        public PeopleRow {
            Objects.requireNonNull(uuid, "uuid");
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(role, "role");
            Objects.requireNonNull(reason, "reason");
            Objects.requireNonNull(until, "until");
        }
    }
}
