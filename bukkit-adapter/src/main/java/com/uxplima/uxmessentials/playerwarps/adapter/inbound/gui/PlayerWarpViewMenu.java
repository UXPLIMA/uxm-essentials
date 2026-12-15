package com.uxplima.uxmessentials.playerwarps.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiConsumer;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.playerwarps.application.FavouritePlayerWarp;
import com.uxplima.uxmessentials.playerwarps.application.RatePlayerWarp;
import com.uxplima.uxmessentials.playerwarps.application.UsePlayerWarp;
import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpRepository;
import com.uxplima.uxmessentials.playerwarps.application.port.WarpFavouriteStore;
import com.uxplima.uxmessentials.playerwarps.application.port.WarpMemberStore;
import com.uxplima.uxmessentials.playerwarps.domain.DisplayName;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarp;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpError;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpId;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpName;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerwarpsMessageKey;
import com.uxplima.uxmessentials.playerwarps.domain.WarpAccess;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.menu.spec.MenuSpecs;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PlayerWarpViewMenu {

    public static final String VIEW_SPEC_ID = "pwarp-view";

    public static final String RATE_SPEC_ID = "pwarp-rate";

    private static final String VIEW_RESOURCE = "modules/playerwarps/gui/pwarp-view.conf";
    private static final String RATE_RESOURCE = "modules/playerwarps/gui/pwarp-rate.conf";

    private final Menus menus;
    private final Scheduler scheduler;
    private final PlayerWarpRepository repository;
    private final WarpFavouriteStore favourites;
    private final WarpMemberStore members;
    private final UsePlayerWarp usePlayerWarp;
    private final FavouritePlayerWarp favouritePlayerWarp;
    private final RatePlayerWarp ratePlayerWarp;
    private final Messages messages;
    private final Notifier notifier;
    private final BiConsumer<Player, PlayerRef> openBrowse;
    private final BiConsumer<Player, PlayerWarpName> openManage;

    public PlayerWarpViewMenu(
            Menus menus,
            Scheduler scheduler,
            PlayerWarpRepository repository,
            WarpFavouriteStore favourites,
            WarpMemberStore members,
            UsePlayerWarp usePlayerWarp,
            FavouritePlayerWarp favouritePlayerWarp,
            RatePlayerWarp ratePlayerWarp,
            Messages messages,
            Notifier notifier,
            BiConsumer<Player, PlayerRef> openBrowse,
            BiConsumer<Player, PlayerWarpName> openManage) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.favourites = Objects.requireNonNull(favourites, "favourites");
        this.members = Objects.requireNonNull(members, "members");
        this.usePlayerWarp = Objects.requireNonNull(usePlayerWarp, "usePlayerWarp");
        this.favouritePlayerWarp = Objects.requireNonNull(favouritePlayerWarp, "favouritePlayerWarp");
        this.ratePlayerWarp = Objects.requireNonNull(ratePlayerWarp, "ratePlayerWarp");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.openBrowse = Objects.requireNonNull(openBrowse, "openBrowse");
        this.openManage = Objects.requireNonNull(openManage, "openManage");
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        MenuText.markup(bindings, "pwarp_view_name", this::name);
        MenuText.markup(bindings, "pwarp_view_lore", this::lore);
        bindings.condition(
                "playerwarps:no-password", (ctx, args) -> !subject(ctx).passwordNeeded());
        bindings.condition(
                "playerwarps:password-required", (ctx, args) -> subject(ctx).passwordNeeded());
        bindings.condition(
                "playerwarps:not-favourited", (ctx, args) -> !subject(ctx).viewerFavourited());
        bindings.condition("playerwarps:favourited", (ctx, args) -> subject(ctx).viewerFavourited());
        bindings.condition("playerwarps:not-owner", (ctx, args) -> !subject(ctx).viewerOwner());
        bindings.condition(
                "playerwarps:viewer-member", (ctx, args) -> subject(ctx).viewerMember());
        bindings.action("pwarp-teleport", this::teleport);
        bindings.action("pwarp-rate", this::rate);
        bindings.action("playerwarps:view-favourite", ctx -> toggleFavourite(ctx, true));
        bindings.action("playerwarps:view-unfavourite", ctx -> toggleFavourite(ctx, false));
        bindings.action("playerwarps:view-rate", ctx -> menus.open(ctx.viewer(), RATE_SPEC_ID, subject(ctx)));
        bindings.action(
                "playerwarps:view-manage",
                ctx -> openManage.accept(ctx.viewer(), subject(ctx).name()));
        bindings.action(
                "playerwarps:view-back", ctx -> openBrowse.accept(ctx.player(), BukkitRefs.toRef(ctx.viewer())));
        bindings.action(
                "playerwarps:rate-back", ctx -> open(ctx.viewer(), subject(ctx).name()));
        menus.registerSpec(VIEW_SPEC_ID, MenuSpecs.loadOrBundled(VIEW_RESOURCE, dataFolder, 3, EngineLog.of(log)));
        menus.registerSpec(RATE_SPEC_ID, MenuSpecs.loadOrBundled(RATE_RESOURCE, dataFolder, 3, EngineLog.of(log)));
    }

    public void open(Player viewer, PlayerWarpName name) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(name, "name");
        scheduler.async(() -> resolve(BukkitRefs.toRef(viewer), name)
                .ifPresentOrElse(
                        subject -> menus.open(viewer, VIEW_SPEC_ID, subject),
                        () -> notifier.send(
                                BukkitRefs.toRef(viewer),
                                PlayerWarpError.NOT_FOUND.messageKey(),
                                Map.of("warp", name.value()))));
    }

    private Optional<Subject> resolve(PlayerRef viewer, PlayerWarpName name) {
        Optional<PlayerWarp> found = repository.findByName(name);
        if (found.isEmpty()) {
            return Optional.empty();
        }
        PlayerWarp warp = found.get();
        PlayerWarpId id = warp.id().orElseThrow();
        boolean owner = warp.owner().uuid().equals(viewer.uuid());
        boolean member = owner || members.roleOf(id, viewer.uuid()).isPresent();
        return Optional.of(new Subject(warp, favourites.contains(viewer.uuid(), id), owner, member));
    }

    private void teleport(MenuActionContext ctx) {
        Subject subject = subject(ctx);
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        PlayerWarpName name = subject.name();
        Optional<String> password = ctx.arg().isBlank() ? Optional.empty() : Optional.of(ctx.arg());
        ctx.player().closeInventory();
        scheduler.async(() -> usePlayerWarp.useFor(viewer, name, password));
    }

    private void toggleFavourite(MenuActionContext ctx, boolean add) {
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        PlayerWarpName name = subject(ctx).name();
        scheduler.async(() -> {
            if (add) {
                favouritePlayerWarp.favourite(viewer, name);
            } else {
                favouritePlayerWarp.unfavourite(viewer, name);
            }
            open(ctx.viewer(), name);
        });
    }

    private void rate(MenuActionContext ctx) {
        int stars = parseStars(ctx.arg());
        if (stars < 1) {
            return;
        }
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        PlayerWarpName name = subject(ctx).name();
        scheduler.async(() -> {
            ratePlayerWarp.rate(viewer, name, stars);
            open(ctx.viewer(), name);
        });
    }

    private String name(MenuContext ctx) {
        Subject subject = subject(ctx);
        return resolve(
                BukkitRefs.toRef(ctx.viewer()),
                PlayerwarpsMessageKey.PWARP_GUI_VIEW_ENTRY_NAME,
                Map.of("warp", displayName(subject)));
    }

    private String lore(MenuContext ctx) {
        PlayerWarp warp = subject(ctx).warp();
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        List<String> lines = new ArrayList<>();
        lines.add(line(viewer, PlayerwarpsMessageKey.PWARP_GUI_VIEW_LORE_OWNER, Map.of("owner", warp.ownerName())));
        lines.add(line(
                viewer,
                PlayerwarpsMessageKey.PWARP_GUI_VIEW_LORE_WORLD,
                Map.of("world", warp.location().world().name())));
        warp.serverId()
                .ifPresent(server -> lines.add(
                        line(viewer, PlayerwarpsMessageKey.PWARP_GUI_VIEW_LORE_SERVER, Map.of("server", server))));
        lines.add(line(
                viewer,
                PlayerwarpsMessageKey.PWARP_GUI_VIEW_LORE_VISITS,
                Map.of("visits", Long.toString(warp.visits().count()))));
        lines.add(line(
                viewer,
                PlayerwarpsMessageKey.PWARP_GUI_VIEW_LORE_UNIQUE,
                Map.of("unique", Integer.toString(warp.visits().uniqueVisitors()))));
        lines.add(line(
                viewer,
                PlayerwarpsMessageKey.PWARP_GUI_VIEW_LORE_RATING,
                Map.of(
                        "rating",
                        rating(warp.ratings().average()),
                        "count",
                        Integer.toString(warp.ratings().count()))));
        lines.add(line(
                viewer,
                PlayerwarpsMessageKey.PWARP_GUI_VIEW_LORE_FAVOURITES,
                Map.of("favourites", Integer.toString(warp.favouriteCount()))));
        if (warp.price().amount().signum() > 0) {
            lines.add(line(
                    viewer,
                    PlayerwarpsMessageKey.PWARP_GUI_VIEW_LORE_PRICE,
                    Map.of(
                            "amount",
                            warp.price().amount().toPlainString(),
                            "currency",
                            warp.price().currencyId())));
        }
        lines.add(line(
                viewer,
                PlayerwarpsMessageKey.PWARP_GUI_VIEW_LORE_ACCESS,
                Map.of("access", warp.access().name().toLowerCase(Locale.ROOT))));
        return String.join("\n", lines);
    }

    private static String displayName(Subject subject) {
        PlayerWarp warp = subject.warp();
        return warp.displayName()
                .map(DisplayName::value)
                .orElseGet(() -> warp.name().value());
    }

    private static String rating(double average) {
        return Double.toString(Math.round(average * 10.0) / 10.0);
    }

    private static int parseStars(String arg) {
        try {
            return Integer.parseInt(arg.strip());
        } catch (NumberFormatException notANumber) {
            return 0;
        }
    }

    private Subject subject(MenuContext ctx) {
        return ctx.subject(Subject.class);
    }

    private Subject subject(MenuActionContext ctx) {
        return ctx.subject(Subject.class);
    }

    private String line(PlayerRef viewer, MessageKey key, Map<String, String> placeholders) {
        return messages.resolve(viewer, key, placeholders);
    }

    private String resolve(PlayerRef viewer, MessageKey key, Map<String, String> placeholders) {
        return messages.resolve(viewer, key, placeholders);
    }

    public record Subject(PlayerWarp warp, boolean viewerFavourited, boolean viewerOwner, boolean viewerMember) {

        public Subject {
            Objects.requireNonNull(warp, "warp");
        }

        public PlayerWarpName name() {
            return warp.name();
        }

        public boolean passwordNeeded() {
            return warp.access() == WarpAccess.PASSWORD && !viewerMember;
        }
    }
}
