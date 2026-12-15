package com.uxplima.uxmessentials.playerwarps.adapter.inbound.gui;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Function;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.playerwarps.application.ArchivePlayerWarp;
import com.uxplima.uxmessentials.playerwarps.application.BuySponsorship;
import com.uxplima.uxmessentials.playerwarps.application.EditPlayerWarp;
import com.uxplima.uxmessentials.playerwarps.application.SponsorConfig;
import com.uxplima.uxmessentials.playerwarps.application.TransferPlayerWarp;
import com.uxplima.uxmessentials.playerwarps.application.WarpAuthorization;
import com.uxplima.uxmessentials.playerwarps.application.WithdrawEarnings;
import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpRepository;
import com.uxplima.uxmessentials.playerwarps.domain.DisplayName;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarp;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpError;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpName;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerwarpsMessageKey;
import com.uxplima.uxmessentials.playerwarps.domain.WarpAccess;
import com.uxplima.uxmessentials.playerwarps.domain.WarpCapability;
import com.uxplima.uxmessentials.playerwarps.domain.WarpDescription;
import com.uxplima.uxmessentials.playerwarps.domain.WarpRole;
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
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmessentials.warps.domain.WarpCost;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.menu.spec.MenuSpecs;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PlayerWarpManageMenu {

    public static final String MANAGE_SPEC_ID = "pwarp-manage";

    private static final String MANAGE_RESOURCE = "modules/playerwarps/gui/pwarp-manage.conf";

    private final Menus menus;
    private final Scheduler scheduler;
    private final PlayerWarpRepository repository;
    private final WarpAuthorization authorization;
    private final EditPlayerWarp editPlayerWarp;
    private final WithdrawEarnings withdrawEarnings;
    private final TransferPlayerWarp transferPlayerWarp;
    private final ArchivePlayerWarp archivePlayerWarp;
    private final BuySponsorship buySponsorship;
    private final PlayerLookup players;
    private final Messages messages;
    private final Notifier notifier;
    private final BiConsumer<Player, PlayerWarpName> openView;
    private final BiConsumer<Player, PlayerWarpName> openMembers;
    private final BiConsumer<Player, PlayerWarpName> openWhitelist;
    private final BiConsumer<Player, PlayerWarpName> openBans;
    private final BiConsumer<Player, PlayerWarpName> openIcon;
    private final boolean sponsorEnabled;
    private final int sponsorDefaultDays;

    public PlayerWarpManageMenu(
            Menus menus,
            Scheduler scheduler,
            PlayerWarpRepository repository,
            WarpAuthorization authorization,
            EditPlayerWarp editPlayerWarp,
            WithdrawEarnings withdrawEarnings,
            TransferPlayerWarp transferPlayerWarp,
            ArchivePlayerWarp archivePlayerWarp,
            BuySponsorship buySponsorship,
            PlayerLookup players,
            Messages messages,
            Notifier notifier,
            SponsorConfig sponsorConfig,
            BiConsumer<Player, PlayerWarpName> openView,
            BiConsumer<Player, PlayerWarpName> openMembers,
            BiConsumer<Player, PlayerWarpName> openWhitelist,
            BiConsumer<Player, PlayerWarpName> openBans,
            BiConsumer<Player, PlayerWarpName> openIcon) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.authorization = Objects.requireNonNull(authorization, "authorization");
        this.editPlayerWarp = Objects.requireNonNull(editPlayerWarp, "editPlayerWarp");
        this.withdrawEarnings = Objects.requireNonNull(withdrawEarnings, "withdrawEarnings");
        this.transferPlayerWarp = Objects.requireNonNull(transferPlayerWarp, "transferPlayerWarp");
        this.archivePlayerWarp = Objects.requireNonNull(archivePlayerWarp, "archivePlayerWarp");
        this.buySponsorship = Objects.requireNonNull(buySponsorship, "buySponsorship");
        this.players = Objects.requireNonNull(players, "players");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        Objects.requireNonNull(sponsorConfig, "sponsorConfig");
        this.sponsorEnabled = sponsorConfig.enabled();
        this.sponsorDefaultDays = sponsorConfig.durationDays();
        this.openView = Objects.requireNonNull(openView, "openView");
        this.openMembers = Objects.requireNonNull(openMembers, "openMembers");
        this.openWhitelist = Objects.requireNonNull(openWhitelist, "openWhitelist");
        this.openBans = Objects.requireNonNull(openBans, "openBans");
        this.openIcon = Objects.requireNonNull(openIcon, "openIcon");
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        MenuText.markup(bindings, "pwarp_manage_name", this::name);
        MenuText.markup(bindings, "pwarp_manage_lore", this::lore);
        bindings.condition("pwarp-viewer-can", this::viewerCan);
        bindings.condition(
                "playerwarps:manage-sponsor", (ctx, args) -> subject(ctx).sponsorEnabled());
        registerActions(bindings);
        menus.registerSpec(MANAGE_SPEC_ID, MenuSpecs.loadOrBundled(MANAGE_RESOURCE, dataFolder, 6, EngineLog.of(log)));
    }

    private void registerActions(MenuBindings bindings) {
        bindings.action("pwarp-rename", this::rename);
        bindings.action("pwarp-displayname", ctx -> editOptional(ctx, DisplayName::of, editPlayerWarp::setDisplayName));
        bindings.action(
                "pwarp-description", ctx -> editOptional(ctx, WarpDescription::of, editPlayerWarp::setDescription));
        bindings.action(
                "playerwarps:manage-icon",
                ctx -> openIcon.accept(ctx.viewer(), subject(ctx).name()));
        bindings.action("pwarp-category", ctx -> editOptional(ctx, s -> s, editPlayerWarp::setCategory));
        bindings.action("pwarp-price", this::setPrice);
        bindings.action("pwarp-password", this::setPassword);
        bindings.action("pwarp-transfer", this::transfer);
        bindings.action("pwarp-sponsor", this::buySponsor);
        bindings.action("playerwarps:manage-access", this::cycleAccess);
        bindings.action("playerwarps:manage-clearpw", this::clearPassword);
        bindings.action("playerwarps:manage-move", this::move);
        bindings.action("playerwarps:manage-withdraw", this::withdraw);
        bindings.action("playerwarps:manage-delete", this::delete);
        bindings.action("playerwarps:manage-back", this::back);
        bindings.action(
                "playerwarps:manage-members",
                ctx -> openMembers.accept(ctx.viewer(), subject(ctx).name()));
        bindings.action(
                "playerwarps:manage-whitelist",
                ctx -> openWhitelist.accept(ctx.viewer(), subject(ctx).name()));
        bindings.action(
                "playerwarps:manage-bans",
                ctx -> openBans.accept(ctx.viewer(), subject(ctx).name()));
    }

    public void open(Player viewer, PlayerWarpName name) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(name, "name");
        scheduler.async(() -> {
            Optional<PlayerWarp> found = repository.findByName(name);
            if (found.isEmpty()) {
                notifier.send(
                        BukkitRefs.toRef(viewer), PlayerWarpError.NOT_FOUND.messageKey(), Map.of("warp", name.value()));
                return;
            }
            PlayerWarp warp = found.get();
            Optional<WarpRole> role = authorization.roleFor(warp, viewer.getUniqueId());
            if (role.isEmpty()) {
                notifier.send(
                        BukkitRefs.toRef(viewer),
                        PlayerWarpError.NO_PERMISSION.messageKey(),
                        Map.of("warp", name.value()));
                return;
            }
            menus.open(viewer, MANAGE_SPEC_ID, new Subject(warp, role.get(), sponsorEnabled));
        });
    }

    private boolean viewerCan(MenuContext ctx, Map<String, String> args) {
        return capability(args.getOrDefault("value", ""))
                .map(capability -> subject(ctx).viewerRole().can(capability))
                .orElse(false);
    }

    private void rename(MenuActionContext ctx) {
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        PlayerWarpName current = subject(ctx).name();
        Optional<PlayerWarpName> parsed = parseName(ctx.arg());
        if (parsed.isEmpty()) {
            notifier.send(viewer, PlayerwarpsMessageKey.PWARP_INVALID_NAME, Map.of("value", ctx.arg()));
            open(ctx.viewer(), current);
            return;
        }
        PlayerWarpName newName = parsed.get();
        scheduler.async(() -> {
            boolean renamed = editPlayerWarp.rename(viewer, current, newName).isOk();
            open(ctx.viewer(), renamed ? newName : current);
        });
    }

    private <T> void editOptional(MenuActionContext ctx, Function<String, T> factory, EditVerb<T> edit) {
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        PlayerWarpName name = subject(ctx).name();
        Optional<String> raw = optionalText(ctx.arg());
        if (raw.isEmpty()) {
            scheduler.async(() -> {
                edit.apply(viewer, name, Optional.empty());
                open(ctx.viewer(), name);
            });
            return;
        }
        T value;
        try {
            value = factory.apply(raw.get());
        } catch (IllegalArgumentException invalid) {
            notifier.send(viewer, PlayerwarpsMessageKey.PWARP_INVALID_NAME, Map.of("value", raw.get()));
            open(ctx.viewer(), name);
            return;
        }
        scheduler.async(() -> {
            edit.apply(viewer, name, Optional.of(value));
            open(ctx.viewer(), name);
        });
    }

    private void cycleAccess(MenuActionContext ctx) {
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        Subject subject = subject(ctx);
        PlayerWarpName name = subject.name();
        WarpAccess next = nextAccess(subject.warp().access());
        scheduler.async(() -> {
            editPlayerWarp.setAccess(viewer, name, next);
            open(ctx.viewer(), name);
        });
    }

    private void setPassword(MenuActionContext ctx) {
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        PlayerWarpName name = subject(ctx).name();
        String password = ctx.arg();
        if (password.isBlank()) {
            open(ctx.viewer(), name);
            return;
        }
        scheduler.async(() -> {
            editPlayerWarp.setPassword(viewer, name, password);
            open(ctx.viewer(), name);
        });
    }

    private void clearPassword(MenuActionContext ctx) {
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        PlayerWarpName name = subject(ctx).name();
        scheduler.async(() -> {
            editPlayerWarp.clearPassword(viewer, name);
            open(ctx.viewer(), name);
        });
    }

    private void setPrice(MenuActionContext ctx) {
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        PlayerWarpName name = subject(ctx).name();
        Optional<WarpCost> price = parsePrice(ctx.arg());
        if (price.isEmpty()) {
            notifier.send(viewer, PlayerwarpsMessageKey.PWARP_INVALID_NAME, Map.of("value", ctx.arg()));
            open(ctx.viewer(), name);
            return;
        }
        scheduler.async(() -> {
            editPlayerWarp.setPrice(viewer, name, price.get());
            open(ctx.viewer(), name);
        });
    }

    private void move(MenuActionContext ctx) {
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        PlayerWarpName name = subject(ctx).name();
        Position at = BukkitRefs.toPosition(Objects.requireNonNull(ctx.player().getLocation(), "player location"));
        scheduler.async(() -> {
            editPlayerWarp.moveHere(viewer, name, at);
            open(ctx.viewer(), name);
        });
    }

    private void withdraw(MenuActionContext ctx) {
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        PlayerWarpName name = subject(ctx).name();
        scheduler.async(() -> {
            withdrawEarnings.withdraw(viewer, name);
            open(ctx.viewer(), name);
        });
    }

    private void transfer(MenuActionContext ctx) {
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        PlayerWarpName name = subject(ctx).name();
        String targetName = ctx.arg().strip();
        if (targetName.isEmpty()) {
            open(ctx.viewer(), name);
            return;
        }
        scheduler.async(() -> {
            NameMatch match = players.matchByName(targetName);
            Optional<PlayerRef> newOwner = match.player();
            if (newOwner.isEmpty()) {
                notifier.send(
                        viewer, match.miss(PlayerwarpsMessageKey.PWARP_INVALID_NAME, Map.of("value", targetName)));
                open(ctx.viewer(), name);
                return;
            }
            if (transferPlayerWarp.transfer(viewer, name, newOwner.get()).isOk()) {
                openView.accept(ctx.viewer(), name);
            } else {
                open(ctx.viewer(), name);
            }
        });
    }

    private void buySponsor(MenuActionContext ctx) {
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        PlayerWarpName name = subject(ctx).name();
        int days = parseDays(ctx.arg());
        scheduler.async(() -> {
            buySponsorship.buy(viewer, name, days);
            open(ctx.viewer(), name);
        });
    }

    private int parseDays(String raw) {
        try {
            return Math.max(1, Integer.parseInt(raw.strip()));
        } catch (NumberFormatException notANumber) {
            return sponsorDefaultDays;
        }
    }

    private void delete(MenuActionContext ctx) {
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        PlayerWarpName name = subject(ctx).name();
        scheduler.async(() -> archivePlayerWarp.archive(viewer, name));
    }

    private void back(MenuActionContext ctx) {
        openView.accept(ctx.viewer(), subject(ctx).name());
    }

    private String name(MenuContext ctx) {
        return messages.resolve(
                BukkitRefs.toRef(ctx.viewer()),
                PlayerwarpsMessageKey.PWARP_GUI_MANAGE_ENTRY_NAME,
                Map.of("warp", displayName(subject(ctx))));
    }

    private String lore(MenuContext ctx) {
        PlayerWarp warp = subject(ctx).warp();
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        List<String> lines = new ArrayList<>();
        lines.add(line(viewer, PlayerwarpsMessageKey.PWARP_GUI_MANAGE_LORE_OWNER, Map.of("owner", warp.ownerName())));
        lines.add(line(
                viewer,
                PlayerwarpsMessageKey.PWARP_GUI_MANAGE_LORE_ACCESS,
                Map.of("access", warp.access().name().toLowerCase(Locale.ROOT))));
        if (warp.price().amount().signum() > 0) {
            lines.add(line(
                    viewer,
                    PlayerwarpsMessageKey.PWARP_GUI_MANAGE_LORE_PRICE,
                    Map.of(
                            "amount",
                            warp.price().amount().toPlainString(),
                            "currency",
                            warp.price().currencyId())));
        }
        lines.add(line(
                viewer,
                PlayerwarpsMessageKey.PWARP_GUI_MANAGE_LORE_BANK,
                Map.of(
                        "amount",
                        warp.earnings().amount().toPlainString(),
                        "currency",
                        warp.earnings().currencyId())));
        warp.categoryId()
                .ifPresent(category -> lines.add(line(
                        viewer, PlayerwarpsMessageKey.PWARP_GUI_MANAGE_LORE_CATEGORY, Map.of("category", category))));
        return String.join("\n", lines);
    }

    private static String displayName(Subject subject) {
        PlayerWarp warp = subject.warp();
        return warp.displayName()
                .map(DisplayName::value)
                .orElseGet(() -> warp.name().value());
    }

    private static WarpAccess nextAccess(WarpAccess current) {
        return switch (current) {
            case PUBLIC -> WarpAccess.PASSWORD;
            case PASSWORD -> WarpAccess.WHITELIST;
            case WHITELIST -> WarpAccess.PRIVATE;
            case PRIVATE -> WarpAccess.PUBLIC;
        };
    }

    private static Optional<WarpCapability> capability(String token) {
        try {
            return Optional.of(WarpCapability.valueOf(token.strip().toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException notACapability) {
            return Optional.empty();
        }
    }

    private static Optional<PlayerWarpName> parseName(String raw) {
        try {
            return Optional.of(PlayerWarpName.of(raw));
        } catch (IllegalArgumentException invalid) {
            return Optional.empty();
        }
    }

    private static Optional<WarpCost> parsePrice(String raw) {
        String[] parts = raw.strip().split("\\s+", 2);
        if (parts[0].isEmpty()) {
            return Optional.empty();
        }
        BigDecimal amount;
        try {
            amount = new BigDecimal(parts[0]);
        } catch (NumberFormatException notANumber) {
            return Optional.empty();
        }
        if (amount.signum() < 0) {
            return Optional.empty();
        }
        return Optional.of(parts.length > 1 ? WarpCost.of(amount, parts[1].strip()) : WarpCost.of(amount));
    }

    private static Optional<String> optionalText(String raw) {
        String trimmed = raw.strip();
        return trimmed.isEmpty() || trimmed.equals("-") ? Optional.empty() : Optional.of(trimmed);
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

    @FunctionalInterface
    private interface EditVerb<T> {
        void apply(PlayerRef actor, PlayerWarpName name, Optional<T> value);
    }

    public record Subject(PlayerWarp warp, WarpRole viewerRole, boolean sponsorEnabled) {

        public Subject {
            Objects.requireNonNull(warp, "warp");
            Objects.requireNonNull(viewerRole, "viewerRole");
        }

        public PlayerWarpName name() {
            return warp.name();
        }
    }
}
