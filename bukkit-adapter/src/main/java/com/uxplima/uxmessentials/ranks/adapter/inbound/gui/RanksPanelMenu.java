package com.uxplima.uxmessentials.ranks.adapter.inbound.gui;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.StringJoiner;
import java.util.stream.Collectors;

import org.bukkit.entity.Player;

import com.google.common.base.CharMatcher;
import com.google.common.base.Splitter;
import com.uxplima.uxmessentials.ranks.application.CurrentRank;
import com.uxplima.uxmessentials.ranks.application.Rankup;
import com.uxplima.uxmessentials.ranks.application.RankupResult;
import com.uxplima.uxmessentials.ranks.application.port.RankEconomy;
import com.uxplima.uxmessentials.ranks.domain.Rank;
import com.uxplima.uxmessentials.ranks.domain.RankLadder;
import com.uxplima.uxmessentials.ranks.domain.RankRequirement;
import com.uxplima.uxmessentials.ranks.domain.RankStanding;
import com.uxplima.uxmessentials.ranks.domain.RanksMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandFeedback;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.menu.spec.MenuSpecs;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class RanksPanelMenu {

    public static final String SPEC_ID = "ranks-panel";

    private static final String SPEC_RESOURCE = "modules/ranks/gui/ranks-panel.conf";

    private static final String NO_REQUIREMENTS = "-";

    private static final String DEFAULT_CURRENCY = "default";

    private static final Splitter WORDS = Splitter.on(CharMatcher.whitespace()).omitEmptyStrings();

    private final Menus menus;
    private final Rankup rankup;
    private final CurrentRank currentRank;
    private final RankLadder ladder;
    private final Scheduler scheduler;
    private final Messages messages;
    private final CommandFeedback feedback;
    private final Optional<RankEconomy> economy;

    public RanksPanelMenu(
            Menus menus,
            Rankup rankup,
            CurrentRank currentRank,
            RankLadder ladder,
            Scheduler scheduler,
            Messages messages,
            Optional<RankEconomy> economy) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.rankup = Objects.requireNonNull(rankup, "rankup");
        this.currentRank = Objects.requireNonNull(currentRank, "currentRank");
        this.ladder = Objects.requireNonNull(ladder, "ladder");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.feedback = new CommandFeedback(messages);
        this.economy = Objects.requireNonNull(economy, "economy");
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        MenuText.markup(bindings, "ranks_current", ctx -> subject(ctx).current());
        MenuText.text(bindings, "ranks_prestige", ctx -> subject(ctx).prestige());
        MenuText.markup(bindings, "ranks_next", ctx -> subject(ctx).next());
        MenuText.text(bindings, "ranks_next_cost", ctx -> subject(ctx).nextCost());
        MenuText.text(bindings, "ranks_next_requirements", ctx -> subject(ctx).nextRequirements());
        bindings.action("ranks:rankup", this::onRankup);
        menus.registerSpec(SPEC_ID, MenuSpecs.loadOrBundled(SPEC_RESOURCE, dataFolder, 3, EngineLog.of(log)));
    }

    public void open(Player player, PlayerRef viewer) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(viewer, "viewer");
        scheduler.async(() -> menus.open(player, SPEC_ID, subjectFor(viewer)));
    }

    private RanksSubject subjectFor(PlayerRef viewer) {
        Optional<RankStanding> standing = currentRank.of(viewer.uuid());
        if (standing.isEmpty() && !ladder.isEmpty()) {
            return new RanksSubject(
                    NO_REQUIREMENTS, NO_REQUIREMENTS, NO_REQUIREMENTS, NO_REQUIREMENTS, NO_REQUIREMENTS);
        }
        if (standing.isEmpty()) {
            String max = messages.resolve(viewer, RanksMessageKey.RANKS_GUI_MAX, Map.of());
            return new RanksSubject(max, "0", max, NO_REQUIREMENTS, NO_REQUIREMENTS);
        }
        RankStanding held = standing.get();
        String current = held.rank().displayName();
        String prestige = Integer.toString(held.prestige().level());
        Optional<Rank> next = ladder.next(held.rank().id());
        if (next.isEmpty()) {
            String max = messages.resolve(viewer, RanksMessageKey.RANKS_GUI_MAX, Map.of());
            return new RanksSubject(current, prestige, max, NO_REQUIREMENTS, NO_REQUIREMENTS);
        }
        Rank target = next.get();
        return new RanksSubject(current, prestige, target.displayName(), cost(target), requirementsOf(viewer, target));
    }

    private String cost(Rank target) {
        BigDecimal amount = BigDecimal.valueOf(target.cost());
        return economy.map(money -> money.format(amount, DEFAULT_CURRENCY)).orElseGet(amount::toPlainString);
    }

    private String requirementsOf(PlayerRef viewer, Rank target) {
        if (target.requirements().isEmpty()) {
            return NO_REQUIREMENTS;
        }
        return target.requirements().stream()
                .map(line -> RankRequirement.parse(line)
                        .map(requirement -> describe(viewer, requirement))
                        .orElse(line))
                .collect(Collectors.joining(", "));
    }

    private String describe(PlayerRef viewer, RankRequirement requirement) {
        String value = requirement.value().strip();
        return switch (requirement.type()) {
            case MONEY -> words(viewer, RanksMessageKey.RANKS_GUI_REQUIREMENT_MONEY, "amount", money(value));
            case PLAYTIME -> words(viewer, RanksMessageKey.RANKS_GUI_REQUIREMENT_PLAYTIME, "time", time(value));
            case PLAYTIME_ACTIVE ->
                words(viewer, RanksMessageKey.RANKS_GUI_REQUIREMENT_PLAYTIME_ACTIVE, "time", time(value));
            case PERMISSION -> words(viewer, RanksMessageKey.RANKS_GUI_REQUIREMENT_PERMISSION, "node", value);
            case PREVIOUS_RANK ->
                words(viewer, RanksMessageKey.RANKS_GUI_REQUIREMENT_PREVIOUS_RANK, "rank", rank(value));
            case PLACEHOLDER -> words(viewer, RanksMessageKey.RANKS_GUI_REQUIREMENT_PLACEHOLDER, "expression", value);
            case ITEM -> item(viewer, value);
        };
    }

    private String words(PlayerRef viewer, RanksMessageKey key, String name, String value) {
        return messages.resolve(viewer, key, Map.of(name, value));
    }

    private String money(String value) {
        try {
            BigDecimal amount = new BigDecimal(value);
            return economy.map(money -> money.format(amount, DEFAULT_CURRENCY)).orElse(value);
        } catch (NumberFormatException notANumber) {
            return value;
        }
    }

    private String rank(String id) {
        return ladder.ranks().stream()
                .filter(rank -> rank.id().value().equalsIgnoreCase(id))
                .map(Rank::displayName)
                .findFirst()
                .orElse(id);
    }

    private String item(PlayerRef viewer, String value) {
        List<String> parts = WORDS.splitToList(value);
        String count = parts.size() > 1 ? parts.get(1) : "1";
        String item =
                parts.get(0).toLowerCase(Locale.ROOT).replace("minecraft:", "").replace('_', ' ');
        return messages.resolve(
                viewer, RanksMessageKey.RANKS_GUI_REQUIREMENT_ITEM, Map.of("count", count, "item", item));
    }

    private static String time(String value) {
        long seconds;
        try {
            seconds = Long.parseLong(value);
        } catch (NumberFormatException notANumber) {
            return value;
        }
        StringJoiner out = new StringJoiner(" ");
        if (seconds >= 3600) {
            out.add(seconds / 3600 + "h");
        }
        if (seconds % 3600 >= 60) {
            out.add(seconds % 3600 / 60 + "m");
        }
        if (seconds % 60 > 0 || seconds == 0) {
            out.add(seconds % 60 + "s");
        }
        return out.toString();
    }

    private void onRankup(MenuActionContext ctx) {
        Player player = ctx.player();
        PlayerRef who = BukkitRefs.toRef(player);
        var unused = rankup.rankUp(who).thenAccept(result -> {
            if (player.isOnline()) {
                render(player, result);
                open(player, who);
            }
        });
    }

    private void render(Player player, RankupResult result) {
        switch (result.status()) {
            case RANKED_UP ->
                feedback.send(player, RanksMessageKey.RANKS_RANKUP_SUCCESS, Map.of("rank", newRankName(result)));
            case ALREADY_MAX -> feedback.send(player, RanksMessageKey.RANKS_RANKUP_MAX);
            case REQUIREMENTS_NOT_MET -> feedback.send(player, RanksMessageKey.RANKS_RANKUP_REQUIREMENTS);
            case CANNOT_AFFORD -> feedback.send(player, RanksMessageKey.RANKS_RANKUP_COST);
            case BUSY -> feedback.send(player, RanksMessageKey.RANKS_RANKUP_BUSY);
            case FAILED -> feedback.send(player, RanksMessageKey.RANKS_RANKUP_FAILED);
        }
    }

    private static String newRankName(RankupResult result) {
        return result.newRank().map(Rank::displayName).orElseThrow();
    }

    private RanksSubject subject(MenuContext ctx) {
        return ctx.subject(RanksSubject.class);
    }

    public record RanksSubject(String current, String prestige, String next, String nextCost, String nextRequirements) {

        public RanksSubject {
            Objects.requireNonNull(current, "current");
            Objects.requireNonNull(prestige, "prestige");
            Objects.requireNonNull(next, "next");
            Objects.requireNonNull(nextCost, "nextCost");
            Objects.requireNonNull(nextRequirements, "nextRequirements");
        }
    }
}
