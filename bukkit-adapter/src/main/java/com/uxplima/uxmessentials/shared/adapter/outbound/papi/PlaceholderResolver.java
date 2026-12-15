package com.uxplima.uxmessentials.shared.adapter.outbound.papi;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.OptionalLong;
import java.util.UUID;

import com.uxplima.uxmessentials.economy.application.MoneyFormat;
import com.uxplima.uxmessentials.economy.application.port.BaltopRow;
import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.messaging.application.port.MuteAnswer;
import com.uxplima.uxmessentials.shared.application.placeholder.PlaceholderCatalog;
import com.uxplima.uxmessentials.shared.application.port.Cooldowns;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vote.application.port.VoteRanking;
import com.uxplima.uxmessentials.vote.domain.VotePeriod;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class PlaceholderResolver {

    public static final String EMPTY = "-";

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.ROOT);

    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT);

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.ROOT);

    private static final String YES = "yes";
    private static final String NO = "no";
    private static final String ALLOW = "allow";

    private static final String REFUSE = "refuse";
    private static final String MAX_RANK = "max";

    private static final String UNLIMITED = "unlimited";

    private static final String KIT_PREFIX = "kit_";
    private static final String KIT_COOLDOWN_PREFIX = "cooldown_";
    private static final String KIT_AVAILABLE_PREFIX = "available_";
    private static final String KIT_HAS_PREFIX = "has_";
    private static final String KIT_COST_PREFIX = "cost_";
    private static final String KIT_CLAIMS_LEFT_PREFIX = "claims_left_";
    private static final String ECONOMY_PREFIX = "economy_";
    private static final String HOMES_PREFIX = "homes_";
    private static final String VAULTS_PREFIX = "vaults_";
    private static final String WARPS_PREFIX = "warps_";
    private static final String WARP_PREFIX = "warp_";
    private static final String PLAYERWARPS_PREFIX = "playerwarps_";
    private static final String PLAYERWARP_PREFIX = "playerwarp_";
    private static final String PRESENCE_PREFIX = "presence_";
    private static final String PLAYERSTATE_PREFIX = "playerstate_";
    private static final String TELEPORT_PREFIX = "teleport_";
    private static final String MODERATION_PREFIX = "moderation_";
    private static final String MESSAGING_PREFIX = "messaging_";
    private static final String STAFF_PREFIX = "staff_";
    private static final String HOLOGRAMS_PREFIX = "holograms_";
    private static final String COMMUNICATION_PREFIX = "communication_";
    private static final String SCOREBOARD_PREFIX = "scoreboard_";
    private static final String TABLIST_PREFIX = "tablist_";
    private static final String BOSSBAR_PREFIX = "bossbar_";
    private static final String REMAINING_PREFIX = "remaining_";
    private static final String NAMETAGS_PREFIX = "nametags_";
    private static final String VILLAGERS_PREFIX = "villagers_";
    private static final String SERVERTWEAKS_PREFIX = "servertweaks_";
    private static final String COMMANDCONTROL_PREFIX = "commandcontrol_";
    private static final String COMMANDCONTROL_ALLOWED_PREFIX = "allowed_";
    private static final String INVROLLBACK_PREFIX = "invrollback_";
    private static final String SKIN_PREFIX = "skin_";
    private static final String POSES_PREFIX = "poses_";
    private static final String WORLDS_PREFIX = "worlds_";
    private static final String MENU_PREFIX = "menu_";
    private static final String MENU_ARGUMENT_PREFIX = "argument_";
    private static final String SERVER_PREFIX = "server_";
    private static final String SERVER_WORLD_PLAYERS_PREFIX = "world_players_";
    private static final String SERVER_WORLD_ENTITIES_PREFIX = "world_entities_";
    private static final String SERVER_WORLD_CHUNKS_PREFIX = "world_chunks_";
    private static final String SERVER_WORLD_TIME_FORMATTED_PREFIX = "world_time_formatted_";
    private static final String SERVER_WORLD_TIME_PREFIX = "world_time_";
    private static final String SERVER_WORLD_WEATHER_PREFIX = "world_weather_";
    private static final String VOTES_PREFIX = "votes_";
    private static final String VOTES_TOP_PREFIX = "top_";
    private static final String VOTES_POSITION_PREFIX = "position_";
    private static final String VOTES_STREAK_PREFIX = "streak_";
    private static final String VOTEPARTY_PREFIX = "voteparty_";
    private static final String OTHER_PLAYER_PREFIX = "p_";

    private static final String PLAYER_PREFIX = "player_";
    private static final String HAND_PREFIX = "hand_";
    private static final String OFFHAND_PREFIX = "offhand_";
    private static final String ITEM_COUNT_PREFIX = "itemcount_";

    private static final String FORMAT_NUMBER_PREFIX = "format_number_";
    private static final String FORMAT_COMPACT_PREFIX = "format_compact_";
    private static final String FORMAT_TIME_PREFIX = "format_time_";
    private static final String PROGRESS_BAR_PREFIX = "progressbar_";
    private static final String STATISTIC_PREFIX = "stat_";
    private static final String SURVIVAL_PREFIX = "survival_";
    private static final String ITEMWORLD_PREFIX = "itemworld_";
    private static final String NPC_PREFIX = "npc_";
    private static final String REGIONS_PREFIX = "regions_";
    private static final String GUARD_PREFIX = "guard_";
    private static final String SECURITY_PREFIX = "security_";
    private static final String MODULE_PREFIX = "module_";
    private static final String ENABLED_SUFFIX = "_enabled";
    private static final String COOLDOWN_PREFIX = "cooldown_";
    private static final String COOLDOWN_ACTIVE_PREFIX = "active_";
    private static final String FORMATTED_SUFFIX = "_formatted";

    private final PlaceholderContexts contexts;

    private final BoardPlaceholders boards;

    public PlaceholderResolver(PlaceholderContexts contexts) {
        this.contexts = Objects.requireNonNull(contexts, "contexts");
        BoardPlaceholders.Words words = contexts.boardWords().orElse((reader, key, values) -> EMPTY);
        this.boards = new BoardPlaceholders(contexts, words);
    }

    public Optional<String> resolve(PlayerRef who, boolean online, String key) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(key, "key");
        String normalized = key.toLowerCase(Locale.ROOT);
        if (normalized.startsWith(OTHER_PLAYER_PREFIX)) {
            return Optional.of(otherPlayer(normalized.substring(OTHER_PLAYER_PREFIX.length())));
        }
        if (normalized.startsWith(KIT_PREFIX)) {
            return Optional.of(kitFamily(who, normalized.substring(KIT_PREFIX.length())));
        }
        if (normalized.startsWith(HAND_PREFIX)) {
            return Optional.of(
                    heldItem(who, PlayerFactsPlaceholders.Hand.MAIN, normalized.substring(HAND_PREFIX.length())));
        }
        if (normalized.startsWith(OFFHAND_PREFIX)) {
            return Optional.of(
                    heldItem(who, PlayerFactsPlaceholders.Hand.OFF, normalized.substring(OFFHAND_PREFIX.length())));
        }
        if (normalized.startsWith(ITEM_COUNT_PREFIX)) {
            return Optional.of(itemCount(who, normalized.substring(ITEM_COUNT_PREFIX.length())));
        }
        if (normalized.startsWith(FORMAT_NUMBER_PREFIX)) {
            return Optional.of(formatNumber(normalized.substring(FORMAT_NUMBER_PREFIX.length())));
        }
        if (normalized.startsWith(FORMAT_COMPACT_PREFIX)) {
            return Optional.of(formatCompact(normalized.substring(FORMAT_COMPACT_PREFIX.length())));
        }
        if (normalized.startsWith(FORMAT_TIME_PREFIX)) {
            return Optional.of(formatTime(normalized.substring(FORMAT_TIME_PREFIX.length())));
        }
        if (normalized.startsWith(PROGRESS_BAR_PREFIX)) {
            return Optional.of(progressBar(normalized.substring(PROGRESS_BAR_PREFIX.length())));
        }
        if (normalized.startsWith(COOLDOWN_PREFIX)) {
            return Optional.of(cooldown(who, normalized.substring(COOLDOWN_PREFIX.length())));
        }
        if (normalized.startsWith(STATISTIC_PREFIX)) {
            return Optional.of(contexts.playerFacts()
                    .map(facts -> statistic(facts, who, normalized.substring(STATISTIC_PREFIX.length())))
                    .orElse(EMPTY));
        }
        if (normalized.startsWith(ECONOMY_PREFIX)) {
            return Optional.of(economyFamily(who, normalized.substring(ECONOMY_PREFIX.length())));
        }
        if (normalized.startsWith(HOMES_PREFIX)) {
            return Optional.of(homesFamily(who, normalized.substring(HOMES_PREFIX.length())));
        }
        if (normalized.startsWith(VAULTS_PREFIX)) {
            return Optional.of(vaultsFamily(who, normalized.substring(VAULTS_PREFIX.length())));
        }
        if (normalized.startsWith(WARPS_PREFIX)) {
            return Optional.of(warpsFamily(who, normalized.substring(WARPS_PREFIX.length())));
        }
        if (normalized.startsWith(WARP_PREFIX)) {
            return Optional.of(warpField(who, normalized.substring(WARP_PREFIX.length())));
        }
        if (normalized.startsWith(PLAYERWARPS_PREFIX)) {
            return Optional.of(playerwarpsFamily(who, normalized.substring(PLAYERWARPS_PREFIX.length())));
        }
        if (normalized.startsWith(PLAYERWARP_PREFIX)) {
            return Optional.of(playerwarpField(who, normalized.substring(PLAYERWARP_PREFIX.length())));
        }
        if (normalized.startsWith(VOTES_PREFIX)) {
            return Optional.of(votes(who, normalized.substring(VOTES_PREFIX.length())));
        }
        if (normalized.startsWith(VOTEPARTY_PREFIX)) {
            return Optional.of(voteparty(normalized.substring(VOTEPARTY_PREFIX.length())));
        }
        if (normalized.startsWith(PRESENCE_PREFIX)) {
            return Optional.of(presence(who, online, normalized.substring(PRESENCE_PREFIX.length())));
        }
        if (normalized.startsWith(PLAYERSTATE_PREFIX)) {
            return Optional.of(playerstate(who, online, normalized.substring(PLAYERSTATE_PREFIX.length())));
        }
        if (normalized.startsWith(PLAYER_PREFIX)) {
            return Optional.of(playerFact(who, normalized.substring(PLAYER_PREFIX.length())));
        }
        if (normalized.startsWith(TELEPORT_PREFIX)) {
            return Optional.of(teleport(who, online, normalized.substring(TELEPORT_PREFIX.length())));
        }
        if (normalized.startsWith(MODERATION_PREFIX)) {
            return Optional.of(moderationFamily(who, normalized.substring(MODERATION_PREFIX.length())));
        }
        if (normalized.startsWith(MESSAGING_PREFIX)) {
            return Optional.of(messaging(who, online, normalized.substring(MESSAGING_PREFIX.length())));
        }
        if (normalized.startsWith(STAFF_PREFIX)) {
            return Optional.of(staff(who, online, normalized.substring(STAFF_PREFIX.length())));
        }
        if (normalized.startsWith(HOLOGRAMS_PREFIX)) {
            return Optional.of(holograms(normalized.substring(HOLOGRAMS_PREFIX.length())));
        }
        if (normalized.startsWith(COMMUNICATION_PREFIX)) {
            return Optional.of(communication(who, online, normalized.substring(COMMUNICATION_PREFIX.length())));
        }
        if (normalized.startsWith(SCOREBOARD_PREFIX)) {
            return Optional.of(scoreboard(who, online, normalized.substring(SCOREBOARD_PREFIX.length())));
        }
        if (normalized.startsWith(TABLIST_PREFIX)) {
            return Optional.of(tablist(who, online, normalized.substring(TABLIST_PREFIX.length())));
        }
        if (normalized.startsWith(BOSSBAR_PREFIX)) {
            return Optional.of(bossBar(who, online, normalized.substring(BOSSBAR_PREFIX.length())));
        }
        if (normalized.startsWith(NAMETAGS_PREFIX)) {
            return Optional.of(nametags(who, online, normalized.substring(NAMETAGS_PREFIX.length())));
        }
        if (normalized.startsWith(VILLAGERS_PREFIX)) {
            return Optional.of(villagers(who, online, normalized.substring(VILLAGERS_PREFIX.length())));
        }
        if (normalized.startsWith(SERVERTWEAKS_PREFIX)) {
            return Optional.of(serverTweaks(normalized.substring(SERVERTWEAKS_PREFIX.length())));
        }
        if (normalized.startsWith(COMMANDCONTROL_PREFIX)) {
            return Optional.of(commandControl(who, online, normalized.substring(COMMANDCONTROL_PREFIX.length())));
        }
        if (normalized.startsWith(INVROLLBACK_PREFIX)) {
            return Optional.of(invrollback(who, normalized.substring(INVROLLBACK_PREFIX.length())));
        }
        if (normalized.startsWith(SKIN_PREFIX)) {
            return Optional.of(skin(who, normalized.substring(SKIN_PREFIX.length())));
        }
        if (normalized.startsWith(POSES_PREFIX)) {
            return Optional.of(poses(who, online, normalized.substring(POSES_PREFIX.length())));
        }
        if (normalized.startsWith(WORLDS_PREFIX)) {
            return Optional.of(worldsFamily(normalized.substring(WORLDS_PREFIX.length())));
        }
        if (normalized.startsWith(MENU_PREFIX)) {
            return Optional.of(menuFamily(who, normalized.substring(MENU_PREFIX.length())));
        }
        if (normalized.startsWith(SURVIVAL_PREFIX)) {
            return Optional.of(survival(who, normalized.substring(SURVIVAL_PREFIX.length())));
        }
        if (normalized.startsWith(ITEMWORLD_PREFIX)) {
            return Optional.of(itemworld(who, normalized.substring(ITEMWORLD_PREFIX.length())));
        }
        if (normalized.startsWith(NPC_PREFIX)) {
            return Optional.of(npc(who, normalized.substring(NPC_PREFIX.length())));
        }
        if (normalized.startsWith(REGIONS_PREFIX)) {
            return Optional.of(regions(who, normalized.substring(REGIONS_PREFIX.length())));
        }
        if (normalized.startsWith(GUARD_PREFIX)) {
            return Optional.of(regions(who, normalized.substring(GUARD_PREFIX.length())));
        }
        if (normalized.startsWith(SECURITY_PREFIX)) {
            return Optional.of(security(who, normalized.substring(SECURITY_PREFIX.length())));
        }
        if (normalized.startsWith(MODULE_PREFIX)) {
            return Optional.of(module(normalized.substring(MODULE_PREFIX.length())));
        }
        if (normalized.startsWith(SERVER_PREFIX)) {
            return Optional.of(serverMetric(normalized.substring(SERVER_PREFIX.length())));
        }
        // such as the ranks module's rank_next, comes back empty and falls through to them.
        Optional<String> board = boards.resolve(who, normalized);
        if (board.isPresent()) {
            return board;
        }
        return switch (normalized) {
            case "balance", "balance_formatted", "baltop_position" -> Optional.of(economy(who, normalized));
            case "afk", "afk_duration", "vanished" -> Optional.of(presence(who, online, normalized));
            case "kits_list" -> Optional.of(kitsList(who));
            case "muted", "jailed" -> Optional.of(moderation(who, normalized));
            case "rank", "rank_next", "rank_next_cost", "rank_position", "rank_total", "rank_progress", "prestige" ->
                Optional.of(ranks(who, normalized));
            default -> Optional.empty();
        };
    }

    private String playerFact(PlayerRef who, String tail) {
        Optional<PlayerFactsPlaceholders> seam = contexts.playerFacts();
        if (seam.isEmpty()) {
            return EMPTY;
        }
        PlayerFactsPlaceholders facts = seam.get();
        if (tail.equals("language")) {
            return facts.language(who).map(PlaceholderResolver::languageCode).orElse(EMPTY);
        }
        Optional<String> fromAccount = accountFact(facts, who, tail);
        if (fromAccount.isPresent()) {
            return fromAccount.get();
        }
        Optional<String> fromIdentity = identityFact(facts, who, tail);
        if (fromIdentity.isPresent()) {
            return fromIdentity.get();
        }
        Optional<String> fromVitals = vitalsFact(facts, who, tail);
        if (fromVitals.isPresent()) {
            return fromVitals.get();
        }
        Optional<String> fromWhere = whereFact(facts, who, tail);
        if (fromWhere.isPresent()) {
            return fromWhere.get();
        }
        Optional<String> fromStatistic = statisticShortcut(facts, who, tail);
        if (fromStatistic.isPresent()) {
            return fromStatistic.get();
        }
        return facts.session(who).map(session -> sessionFact(session, tail)).orElse(EMPTY);
    }

    private static String languageCode(Locale language) {
        return language.toLanguageTag().toLowerCase(Locale.ROOT).replace('-', '_');
    }

    private static Optional<String> identityFact(PlayerFactsPlaceholders facts, PlayerRef who, String tail) {
        return switch (tail) {
            case "name",
                    "display_name",
                    "uuid",
                    "ip",
                    "locale",
                    "gamemode",
                    "flying",
                    "can_fly",
                    "fly_speed",
                    "walk_speed",
                    "bed",
                    "has_bed",
                    "compass" ->
                Optional.of(facts.identity(who)
                        .map(identity -> identity(identity, tail))
                        .orElse(EMPTY));
            default -> Optional.empty();
        };
    }

    private static String identity(PlayerFactsPlaceholders.Identity identity, String tail) {
        return switch (tail) {
            case "name" -> identity.name();
            case "display_name" -> identity.displayName();
            case "uuid" -> identity.uuid();
            case "ip" -> identity.address().orElse(EMPTY);
            case "locale" -> identity.locale().isEmpty() ? EMPTY : identity.locale();
            case "gamemode" -> identity.gameMode().isEmpty() ? EMPTY : identity.gameMode();
            case "flying" -> bool(identity.flying());
            case "can_fly" -> bool(identity.allowFlight());
            case "fly_speed" -> decimal(identity.flySpeed());
            case "walk_speed" -> decimal(identity.walkSpeed());
            case "bed" -> identity.bed().map(PlaceholderResolver::place).orElse(EMPTY);
            case "has_bed" -> bool(identity.bed().isPresent());
            case "compass" -> identity.compass().map(PlaceholderResolver::place).orElse(EMPTY);
            default -> EMPTY;
        };
    }

    private static String place(PlayerFactsPlaceholders.Position position) {
        return position.world() + " " + (int) Math.floor(position.x()) + " "
                + (int) Math.floor(position.y()) + " "
                + (int) Math.floor(position.z());
    }

    private static Optional<String> vitalsFact(PlayerFactsPlaceholders facts, PlayerRef who, String tail) {
        return switch (tail) {
            case "health",
                    "health_rounded",
                    "health_max",
                    "health_percent",
                    "food",
                    "saturation",
                    "air",
                    "air_max",
                    "armor",
                    "absorption",
                    "burning" ->
                Optional.of(
                        facts.vitals(who).map(vitals -> vitals(vitals, tail)).orElse(EMPTY));
            default -> Optional.empty();
        };
    }

    private static String vitals(PlayerFactsPlaceholders.Vitals vitals, String tail) {
        return switch (tail) {
            case "health" -> decimal(vitals.health());
            case "health_rounded" -> Long.toString(Math.round(vitals.health()));
            case "health_max" -> decimal(vitals.maxHealth());
            case "health_percent" -> percent(vitals.health(), vitals.maxHealth());
            case "food" -> Integer.toString(vitals.food());
            case "saturation" -> decimal(vitals.saturation());
            case "air" -> Integer.toString(vitals.air());
            case "air_max" -> Integer.toString(vitals.maxAir());
            case "armor" -> decimal(vitals.armor());
            case "absorption" -> decimal(vitals.absorption());
            case "burning" -> bool(vitals.burning());
            default -> EMPTY;
        };
    }

    private static String percent(double part, double whole) {
        return whole <= 0 ? "0" : Long.toString(Math.round(part / whole * 100));
    }

    private static Optional<String> whereFact(PlayerFactsPlaceholders facts, PlayerRef who, String tail) {
        return switch (tail) {
            case "x",
                    "y",
                    "z",
                    "x_exact",
                    "y_exact",
                    "z_exact",
                    "yaw",
                    "pitch",
                    "direction",
                    "biome",
                    "block_below",
                    "light",
                    "world_environment",
                    "location" ->
                Optional.of(facts.where(who).map(where -> where(where, tail)).orElse(EMPTY));
            default -> Optional.empty();
        };
    }

    private static String where(PlayerFactsPlaceholders.Where where, String tail) {
        return switch (tail) {
            case "x" -> Long.toString((long) Math.floor(where.x()));
            case "y" -> Long.toString((long) Math.floor(where.y()));
            case "z" -> Long.toString((long) Math.floor(where.z()));
            case "x_exact" -> decimal(where.x());
            case "y_exact" -> decimal(where.y());
            case "z_exact" -> decimal(where.z());
            case "yaw" -> decimal(where.yaw());
            case "pitch" -> decimal(where.pitch());
            case "direction" -> direction(where.yaw());
            case "biome" -> where.biome();
            case "block_below" -> where.blockBelow();
            case "light" -> Integer.toString(where.light());
            case "world_environment" -> where.environment();
            case "location" ->
                where.world() + " " + (long) Math.floor(where.x()) + " " + (long) Math.floor(where.y()) + " "
                        + (long) Math.floor(where.z());
            default -> EMPTY;
        };
    }

    private static String direction(float yaw) {
        String[] points = {"south", "south_west", "west", "north_west", "north", "north_east", "east", "south_east"};
        float normalized = (yaw % 360 + 360) % 360;
        return points[(int) Math.floor((normalized + 22.5f) / 45f) % points.length];
    }

    private static Optional<String> statisticShortcut(PlayerFactsPlaceholders facts, PlayerRef who, String tail) {
        String statistic =
                switch (tail) {
                    case "deaths" -> "deaths";
                    case "kills" -> "player_kills";
                    case "mob_kills" -> "mob_kills";
                    default -> "";
                };
        if (statistic.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(statistic(facts, who, statistic));
    }

    private static String statistic(PlayerFactsPlaceholders facts, PlayerRef who, String tail) {
        OptionalLong whole = facts.statistic(who, tail, "");
        if (whole.isPresent()) {
            return Long.toString(whole.getAsLong());
        }
        int cut = tail.lastIndexOf('_');
        while (cut > 0) {
            OptionalLong qualified = facts.statistic(who, tail.substring(0, cut), tail.substring(cut + 1));
            if (qualified.isPresent()) {
                return Long.toString(qualified.getAsLong());
            }
            cut = tail.lastIndexOf('_', cut - 1);
        }
        return EMPTY;
    }

    private static Optional<String> accountFact(PlayerFactsPlaceholders facts, PlayerRef who, String tail) {
        return switch (tail) {
            case "first_join",
                    "first_join_date",
                    "last_seen",
                    "last_seen_date",
                    "playtime",
                    "playtime_formatted",
                    "playtime_days",
                    "playtime_hours",
                    "playtime_minutes",
                    "playtime_seconds",
                    "banned" ->
                Optional.of(facts.account(who)
                        .map(account -> account(account, tail))
                        .orElse(EMPTY));
            default -> Optional.empty();
        };
    }

    private static String account(PlayerFactsPlaceholders.Account account, String tail) {
        Duration played = account.playtime();
        return switch (tail) {
            case "first_join", "first_join_date" ->
                account.firstPlayed().map(PlaceholderResolver::date).orElse(EMPTY);
            case "last_seen", "last_seen_date" ->
                account.lastSeen().map(PlaceholderResolver::date).orElse(EMPTY);
            case "playtime" -> Long.toString(played.toHours());
            case "playtime_formatted" -> PlaceholderDurations.compact(played);
            case "playtime_days" -> Long.toString(played.toDays());
            case "playtime_hours" -> Long.toString(played.toHours());
            case "playtime_minutes" -> Long.toString(played.toMinutes());
            case "playtime_seconds" -> Long.toString(played.toSeconds());
            case "banned" -> bool(account.banned());
            default -> EMPTY;
        };
    }

    private static String sessionFact(PlayerFactsPlaceholders.Session session, String tail) {
        return switch (tail) {
            case "ping" -> Integer.toString(session.ping());
            case "sneaking" -> bool(session.sneaking());
            case "sprinting" -> bool(session.sprinting());
            case "op" -> bool(session.op());
            case "world" -> session.world();
            case "world_time" -> Long.toString(session.worldTime());
            case "world_time_formatted" -> clockTime(session.worldTime());
            case "world_weather" -> weather(session);
            case "level" -> Integer.toString(session.level());
            case "exp_total" -> Integer.toString(session.totalExperience());
            case "exp_to_next" -> Integer.toString(session.experienceToNextLevel());
            case "exp_progress" -> decimal(session.experienceProgress());
            case "exp_percent" -> Long.toString(Math.round(session.experienceProgress() * 100));
            default -> EMPTY;
        };
    }

    private static String clockTime(long ticks) {
        long minutesOfDay = (ticks / 1_000 * 60 + ticks % 1_000 * 60 / 1_000 + 6 * 60) % 1_440;
        return String.format(Locale.ROOT, "%02d:%02d", minutesOfDay / 60, minutesOfDay % 60);
    }

    private static String weather(PlayerFactsPlaceholders.Session session) {
        return sky(session.worldStorming(), session.worldThundering());
    }

    private static String date(Instant instant) {
        return DATE.format(instant.atZone(ZoneId.systemDefault()));
    }

    private String heldItem(PlayerRef who, PlayerFactsPlaceholders.Hand hand, String tail) {
        Optional<PlayerFactsPlaceholders> seam = contexts.playerFacts();
        if (seam.isEmpty()) {
            return EMPTY;
        }
        return seam.get().held(who, hand).map(item -> itemField(item, tail)).orElse(EMPTY);
    }

    private static String itemField(PlayerFactsPlaceholders.HeldItem item, String tail) {
        return switch (tail) {
            case "type" -> item.type();
            case "name" -> item.name();
            case "amount" -> Integer.toString(item.amount());
            case "damage" -> Integer.toString(item.damage());
            case "durability" -> Integer.toString(Math.max(0, item.maxDurability() - item.damage()));
            case "durability_max" -> Integer.toString(item.maxDurability());
            case "enchants" -> item.enchantments().isEmpty() ? EMPTY : String.join(", ", item.enchantments());
            case "enchants_count" -> Integer.toString(item.enchantments().size());
            case "lore" -> item.lore().isEmpty() ? EMPTY : String.join(" ", item.lore());
            case "model" -> optionalIntOr(item.model());
            default -> EMPTY;
        };
    }

    private String itemCount(PlayerRef who, String material) {
        Optional<PlayerFactsPlaceholders> seam = contexts.playerFacts();
        if (seam.isEmpty() || material.isBlank()) {
            return EMPTY;
        }
        return optionalIntOr(seam.get().itemCount(who, material));
    }

    public Optional<String> resolveRelational(PlayerRef viewer, PlayerRef target, String key) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(key, "key");
        return switch (key.toLowerCase(Locale.ROOT)) {
            case "cansee" -> Optional.of(bool(canSee(viewer, target)));
            case "hidden" -> Optional.of(bool(!canSee(viewer, target)));
            case "ignoring" -> Optional.of(bool(ignores(viewer, target)));
            case "ignored_by" -> Optional.of(bool(ignores(target, viewer)));
            case "same_world" -> Optional.of(bool(sameWorld(viewer, target)));
            case "distance" -> Optional.of(distance(viewer, target));
            case "trading" ->
                Optional.of(bool(contexts.trade()
                        .map(seam -> seam.isTradingWith(viewer, target))
                        .orElse(false)));
            case "prefix" ->
                Optional.of(contexts.communication()
                        .map(seam -> seam.prefix(target, viewer))
                        .orElse(""));
            case "suffix" ->
                Optional.of(contexts.communication()
                        .map(seam -> seam.suffix(target, viewer))
                        .orElse(""));
            default -> Optional.empty();
        };
    }

    private boolean canSee(PlayerRef viewer, PlayerRef target) {
        return contexts.visibility()
                .map(gate -> !gate.isHiddenFrom(viewer, target))
                .orElse(true);
    }

    private boolean ignores(PlayerRef owner, PlayerRef other) {
        return contexts.messaging().map(seam -> seam.ignores(owner, other)).orElse(false);
    }

    private boolean sameWorld(PlayerRef viewer, PlayerRef target) {
        Optional<PlayerFactsPlaceholders> seam = contexts.playerFacts();
        if (seam.isEmpty()) {
            return false;
        }
        Optional<PlayerFactsPlaceholders.Position> here = seam.get().position(viewer);
        Optional<PlayerFactsPlaceholders.Position> there = seam.get().position(target);
        return here.isPresent()
                && there.isPresent()
                && here.get().world().equals(there.get().world());
    }

    private String distance(PlayerRef viewer, PlayerRef target) {
        Optional<PlayerFactsPlaceholders> seam = contexts.playerFacts();
        if (seam.isEmpty()) {
            return EMPTY;
        }
        Optional<PlayerFactsPlaceholders.Position> here = seam.get().position(viewer);
        Optional<PlayerFactsPlaceholders.Position> there = seam.get().position(target);
        if (here.isEmpty()
                || there.isEmpty()
                || !here.get().world().equals(there.get().world())) {
            return EMPTY;
        }
        double dx = here.get().x() - there.get().x();
        double dy = here.get().y() - there.get().y();
        double dz = here.get().z() - there.get().z();
        return decimal(Math.sqrt(dx * dx + dy * dy + dz * dz));
    }

    private static String formatNumber(String raw) {
        return PlaceholderFormats.number(raw).orElse(EMPTY);
    }

    private static String formatCompact(String raw) {
        return PlaceholderFormats.compact(raw).orElse(EMPTY);
    }

    private static String formatTime(String raw) {
        return PlaceholderFormats.time(raw).orElse(EMPTY);
    }

    private static String progressBar(String tail) {
        return PlaceholderFormats.progressBar(tail).orElse(EMPTY);
    }

    private String cooldown(PlayerRef who, String tail) {
        Optional<Cooldowns> seam = contexts.cooldowns();
        if (seam.isEmpty()) {
            return EMPTY;
        }
        if (tail.startsWith(COOLDOWN_ACTIVE_PREFIX)) {
            String label = tail.substring(COOLDOWN_ACTIVE_PREFIX.length());
            return label.isBlank()
                    ? EMPTY
                    : bool(remaining(seam.get(), who, label).isPresent());
        }
        boolean formatted = tail.endsWith(FORMATTED_SUFFIX);
        String label = formatted ? tail.substring(0, tail.length() - FORMATTED_SUFFIX.length()) : tail;
        if (label.isBlank()) {
            return EMPTY;
        }
        Duration left = remaining(seam.get(), who, label).orElse(Duration.ZERO);
        return formatted ? PlaceholderDurations.compact(left) : Long.toString(left.toSeconds());
    }

    private static Optional<Duration> remaining(Cooldowns gate, PlayerRef who, String label) {
        return gate.checkLabel(who, label).asError();
    }

    private String otherPlayer(String tail) {
        Optional<PlayerLookup> seam = contexts.players();
        if (seam.isEmpty()) {
            return EMPTY;
        }
        for (int split = tail.indexOf('_'); split > 0; split = tail.indexOf('_', split + 1)) {
            String key = tail.substring(split + 1);
            if (key.startsWith(OTHER_PLAYER_PREFIX)
                    || PlaceholderCatalog.find(key).isEmpty()) {
                continue;
            }
            Optional<PlayerRef> target = seam.get().findByName(tail.substring(0, split));
            if (target.isEmpty()) {
                return EMPTY;
            }
            PlayerRef who = target.get();
            return resolve(who, seam.get().isOnline(who.uuid()), key).orElse(EMPTY);
        }
        return EMPTY;
    }

    private String ranks(PlayerRef who, String key) {
        Optional<RanksPlaceholders> seam = contexts.ranks();
        if (seam.isEmpty()) {
            return EMPTY;
        }
        Optional<RanksPlaceholders.Standing> standing = seam.get().standing(who);
        if (standing.isEmpty()) {
            return EMPTY;
        }
        RanksPlaceholders.Standing held = standing.get();
        return switch (key) {
            case "rank" -> held.rank();
            case "rank_next" -> held.next().orElse(MAX_RANK);
            case "rank_next_cost" -> optionalLongOr(held.nextCost());
            case "rank_position" -> Integer.toString(held.position());
            case "rank_total" -> Integer.toString(held.total());
            case "rank_progress" -> ladderProgress(held);
            case "prestige" -> Integer.toString(held.prestige());
            default -> EMPTY;
        };
    }

    private static String ladderProgress(RanksPlaceholders.Standing held) {
        if (held.total() <= 0) {
            return EMPTY;
        }
        return Long.toString(Math.round(held.position() * 100.0 / held.total()));
    }

    private static String optionalLongOr(OptionalLong value) {
        return value.isPresent() ? Long.toString(value.getAsLong()) : EMPTY;
    }

    private String homesFamily(PlayerRef who, String tail) {
        Optional<HomesPlaceholders> seam = contexts.homes();
        if (seam.isEmpty()) {
            return EMPTY;
        }
        HomesPlaceholders homes = seam.get();
        switch (tail) {
            case "count" -> {
                return Integer.toString(homes.count(who));
            }
            case "limit" -> {
                int limit = homes.limit(who);
                return limit < 0 ? unlimited() : Integer.toString(limit);
            }
            case "left" -> {
                int limit = homes.limit(who);
                return limit < 0 ? unlimited() : Integer.toString(Math.max(0, limit - homes.count(who)));
            }
            case "list" -> {
                List<HomesPlaceholders.HomeView> all = homes.list(who);
                return all.isEmpty() ? EMPTY : joinNames(all);
            }
            default -> {
                if (tail.startsWith("exists_")) {
                    return homeExists(homes.list(who), tail.substring("exists_".length()));
                }
                return indexedHome(homes.list(who), tail);
            }
        }
    }

    private static String joinNames(List<HomesPlaceholders.HomeView> homes) {
        StringBuilder names = new StringBuilder();
        for (HomesPlaceholders.HomeView home : homes) {
            if (names.length() > 0) {
                names.append(", ");
            }
            names.append(home.name());
        }
        return names.toString();
    }

    private static String homeExists(List<HomesPlaceholders.HomeView> homes, String label) {
        if (label.isBlank()) {
            return NO;
        }
        boolean present = homes.stream().anyMatch(home -> home.name().equalsIgnoreCase(label));
        return bool(present);
    }

    private static String indexedHome(List<HomesPlaceholders.HomeView> homes, String tail) {
        List<String> parts = List.of(tail.split("_", 2));
        int index;
        try {
            index = Integer.parseInt(parts.get(0));
        } catch (NumberFormatException ignored) {
            return EMPTY;
        }
        if (index < 1 || index > homes.size()) {
            return EMPTY;
        }
        HomesPlaceholders.HomeView home = homes.get(index - 1);
        if (parts.size() == 1) {
            return home.name();
        }
        return switch (parts.get(1)) {
            case "world" -> home.world();
            case "x" -> Integer.toString(home.blockX());
            case "y" -> Integer.toString(home.blockY());
            case "z" -> Integer.toString(home.blockZ());
            default -> EMPTY;
        };
    }

    private String economy(PlayerRef who, String key) {
        return economyFamily(who, key);
    }

    private String economyFamily(PlayerRef who, String tail) {
        Optional<EconomyPlaceholders> seam = contexts.economy();
        if (seam.isEmpty()) {
            return EMPTY;
        }
        try {
            return economyTail(who, seam.get(), tail);
        } catch (RuntimeException unreadable) {
            return EMPTY;
        }
    }

    private String economyTail(PlayerRef who, EconomyPlaceholders economy, String tail) {
        switch (tail) {
            case "balance" -> {
                return plainAmount(economy.balance(who));
            }
            case "balance_formatted" -> {
                return economy.formatted(who);
            }
            case "balance_compact", "balance_short" -> {
                return economy.compact(who);
            }
            case "baltop_position" -> {
                return baltopPosition(economy.baltopPosition(who));
            }
            case "currency_name" -> {
                return economy.defaultCurrency().plural();
            }
            case "currency_symbol" -> {
                return economy.defaultCurrency().symbol();
            }
            default -> {
                if (tail.startsWith("balance_formatted_")) {
                    return currencyBalanceFormatted(who, economy, tail.substring("balance_formatted_".length()));
                }
                if (tail.startsWith("balance_")) {
                    return currencyBalance(who, economy, tail.substring("balance_".length()));
                }
                if (tail.startsWith("baltop_")) {
                    return baltop(economy, tail.substring("baltop_".length()));
                }
                return EMPTY;
            }
        }
    }

    private static String currencyBalance(PlayerRef who, EconomyPlaceholders economy, String currencyId) {
        return economy.currency(currencyId)
                .map(currency -> plainAmount(economy.balance(who, currency)))
                .orElse(EMPTY);
    }

    private static String currencyBalanceFormatted(PlayerRef who, EconomyPlaceholders economy, String currencyId) {
        return economy.currency(currencyId)
                .map(currency -> MoneyFormat.withSymbol(economy.balance(who, currency)))
                .orElse(EMPTY);
    }

    private String baltop(EconomyPlaceholders economy, String tail) {
        List<String> parts = List.of(tail.split("_", 3));
        if (parts.size() == 3 && !isInteger(parts.get(0))) {
            Optional<Currency> currency = economy.currency(parts.get(0));
            if (currency.isEmpty()) {
                return EMPTY;
            }
            return baltopRow(economy, currency.get(), parts.get(1), parts.get(2));
        }
        if (parts.size() >= 2) {
            return baltopRow(economy, economy.defaultCurrency(), parts.get(0), parts.get(1));
        }
        return EMPTY;
    }

    private String baltopRow(EconomyPlaceholders economy, Currency currency, String rankToken, String field) {
        int rank;
        try {
            rank = Integer.parseInt(rankToken);
        } catch (NumberFormatException ignored) {
            return EMPTY;
        }
        Optional<BaltopRow> row = economy.baltopRow(currency, rank);
        if (row.isEmpty()) {
            return EMPTY;
        }
        BaltopRow entry = row.get();
        return switch (field) {
            case "name" -> entry.owner().name();
            case "uuid" -> entry.owner().uuid().toString();
            case "amount" -> plainAmount(entry.balance());
            case "formatted" -> MoneyFormat.withSymbol(entry.balance());
            default -> EMPTY;
        };
    }

    private static boolean isInteger(String token) {
        try {
            Integer.parseInt(token);
            return true;
        } catch (NumberFormatException ignored) {
            return false;
        }
    }

    private String presence(PlayerRef who, boolean online, String key) {
        Optional<PresencePlaceholders> seam = contexts.presence();
        if (seam.isEmpty() || !online) {
            return EMPTY;
        }
        Optional<PresencePlaceholders.Snapshot> snapshot = seam.get().snapshot(who);
        if (snapshot.isEmpty()) {
            return EMPTY;
        }
        PresencePlaceholders.Snapshot state = snapshot.get();
        return switch (key) {
            case "afk" -> bool(state.afk());
            case "afk_duration", "afk_since" -> state.afk() ? PlaceholderDurations.compact(state.afkFor()) : EMPTY;
            case "afk_reason" -> state.afk() ? state.afkReason().orElse(EMPTY) : EMPTY;
            case "nickname" -> state.nickname();
            case "realname" -> who.name();
            case "vanished" -> bool(state.vanished());
            default -> EMPTY;
        };
    }

    private String playerstate(PlayerRef who, boolean online, String key) {
        Optional<PlayerstatePlaceholders> seam = contexts.playerstate();
        if (seam.isEmpty() || !online) {
            return EMPTY;
        }
        Optional<PlayerstatePlaceholders.Snapshot> snapshot = seam.get().snapshot(who);
        return snapshot.map(state -> playerstateField(state, key)).orElse(EMPTY);
    }

    private static String playerstateField(PlayerstatePlaceholders.Snapshot state, String key) {
        return switch (key) {
            case "gamemode" -> state.gamemode();
            case "fly" -> bool(state.flightAllowed());
            case "flying" -> bool(state.flying());
            case "god" -> bool(state.god());
            case "speed" -> decimal(state.flying() ? state.flySpeed() : state.walkSpeed());
            case "walk_speed" -> decimal(state.walkSpeed());
            case "fly_speed" -> decimal(state.flySpeed());
            case "health" -> decimal(state.health());
            case "max_health" -> decimal(state.maxHealth());
            case "food" -> Integer.toString(state.food());
            case "level" -> Integer.toString(state.level());
            case "xp" -> decimal(state.experienceProgress());
            case "world" -> state.world();
            case "x" -> Integer.toString(state.blockX());
            case "y" -> Integer.toString(state.blockY());
            case "z" -> Integer.toString(state.blockZ());
            case "biome" -> state.biome();
            case "playtime" -> Long.toString(state.playtime().toHours());
            case "playtime_formatted" -> PlaceholderDurations.compact(state.playtime());
            default -> EMPTY;
        };
    }

    private String kitFamily(PlayerRef who, String tail) {
        Optional<KitsPlaceholders> seam = contexts.kits();
        if (seam.isEmpty()) {
            return EMPTY;
        }
        KitsPlaceholders kits = seam.get();
        if (tail.startsWith(KIT_COOLDOWN_PREFIX)) {
            return kitCooldown(kits, who, tail.substring(KIT_COOLDOWN_PREFIX.length()));
        }
        if (tail.startsWith(KIT_AVAILABLE_PREFIX)) {
            return kitId(tail.substring(KIT_AVAILABLE_PREFIX.length()))
                    .flatMap(id -> kits.available(who, id))
                    .map(PlaceholderResolver::bool)
                    .orElse(EMPTY);
        }
        if (tail.startsWith(KIT_HAS_PREFIX)) {
            return kitId(tail.substring(KIT_HAS_PREFIX.length()))
                    .flatMap(id -> kits.hasPermission(who, id))
                    .map(PlaceholderResolver::bool)
                    .orElse(EMPTY);
        }
        if (tail.startsWith(KIT_COST_PREFIX)) {
            return kitId(tail.substring(KIT_COST_PREFIX.length()))
                    .flatMap(kits::cost)
                    .map(PlaceholderResolver::kitCost)
                    .orElse(EMPTY);
        }
        if (tail.startsWith(KIT_CLAIMS_LEFT_PREFIX)) {
            return kitId(tail.substring(KIT_CLAIMS_LEFT_PREFIX.length()))
                    .flatMap(id -> kits.claimsLeft(who, id))
                    .map(left -> left < 0 ? unlimited() : Integer.toString(left))
                    .orElse(EMPTY);
        }
        return EMPTY;
    }

    private static String kitCooldown(KitsPlaceholders kits, PlayerRef who, String tail) {
        String id = tail.endsWith("_formatted") ? tail.substring(0, tail.length() - "_formatted".length()) : tail;
        return kitId(id)
                .flatMap(kitId -> kits.cooldownRemaining(who, kitId))
                .map(PlaceholderDurations::compact)
                .orElse(EMPTY);
    }

    private String kitsList(PlayerRef who) {
        Optional<KitsPlaceholders> seam = contexts.kits();
        if (seam.isEmpty()) {
            return EMPTY;
        }
        List<String> ids = seam.get().usableIds(who);
        return ids.isEmpty() ? EMPTY : String.join(", ", ids);
    }

    private static Optional<String> kitId(String tail) {
        return tail.isBlank() ? Optional.empty() : Optional.of(tail);
    }

    private static String kitCost(java.math.BigDecimal amount) {
        return amount.signum() == 0 ? "free" : amount.toPlainString();
    }

    private String vaultsFamily(PlayerRef who, String tail) {
        Optional<VaultsPlaceholders> seam = contexts.vaults();
        if (seam.isEmpty()) {
            return EMPTY;
        }
        VaultsPlaceholders vaults = seam.get();
        return switch (tail) {
            case "count" -> Integer.toString(vaults.count(who));
            case "max" -> {
                int max = vaults.max(who);
                yield max < 0 ? unlimited() : Integer.toString(max);
            }
            case "left" -> {
                int max = vaults.max(who);
                yield max < 0 ? unlimited() : Integer.toString(Math.max(0, max - vaults.count(who)));
            }
            case "size" -> Integer.toString(vaults.size(who));
            default -> EMPTY;
        };
    }

    private String worldsFamily(String tail) {
        Optional<WorldsPlaceholders> seam = contexts.worlds();
        if (seam.isEmpty()) {
            return EMPTY;
        }
        WorldsPlaceholders worlds = seam.get();
        return switch (tail) {
            case "managed_count" -> Integer.toString(worlds.managedCount());
            case "loaded_count" -> Integer.toString(worlds.loadedCount());
            case "default" -> worlds.defaultWorld().orElse(EMPTY);
            case "default_players" -> Integer.toString(worlds.defaultWorldPlayers());
            default -> EMPTY;
        };
    }

    private String menuFamily(PlayerRef who, String tail) {
        Optional<MenuPlaceholders> seam = contexts.menu();
        if (seam.isEmpty()) {
            return tail.equals("is_in_menu") ? NO : EMPTY;
        }
        MenuPlaceholders menu = seam.get();
        UUID uuid = who.uuid();
        if (tail.startsWith(MENU_ARGUMENT_PREFIX)) {
            return menu.argument(uuid, tail.substring(MENU_ARGUMENT_PREFIX.length()))
                    .orElse(EMPTY);
        }
        return switch (tail) {
            case "is_in_menu" -> bool(menu.inMenu(uuid));
            case "opened" -> menu.openedMenu(uuid).orElse(EMPTY);
            case "last" -> menu.lastMenu(uuid).orElse(EMPTY);
            case "page" -> optionalIntOr(menu.page(uuid));
            case "rows" -> optionalIntOr(menu.rows(uuid));
            default -> EMPTY;
        };
    }

    private static String optionalIntOr(OptionalInt value) {
        return value.isPresent() ? Integer.toString(value.getAsInt()) : EMPTY;
    }

    private String warpsFamily(PlayerRef who, String tail) {
        Optional<WarpsPlaceholders> seam = contexts.warps();
        if (seam.isEmpty()) {
            return EMPTY;
        }
        WarpsPlaceholders warps = seam.get();
        return switch (tail) {
            case "count" -> Integer.toString(warps.count(who));
            case "list" -> {
                List<String> names = warps.accessibleNames(who);
                yield names.isEmpty() ? EMPTY : String.join(", ", names);
            }
            default -> EMPTY;
        };
    }

    private String warpField(PlayerRef who, String tail) {
        Optional<WarpsPlaceholders> seam = contexts.warps();
        if (seam.isEmpty()) {
            return EMPTY;
        }
        int split = tail.lastIndexOf('_');
        if (split <= 0 || split == tail.length() - 1) {
            return EMPTY;
        }
        String name = tail.substring(0, split);
        String field = tail.substring(split + 1);
        Optional<WarpsPlaceholders.WarpView> view = seam.get().find(who, name);
        if (view.isEmpty()) {
            return EMPTY;
        }
        WarpsPlaceholders.WarpView warp = view.get();
        return switch (field) {
            case "world" -> warp.world();
            case "x" -> Integer.toString(warp.blockX());
            case "y" -> Integer.toString(warp.blockY());
            case "z" -> Integer.toString(warp.blockZ());
            case "visits" -> Long.toString(warp.visits());
            case "owner" -> warp.owner();
            case "cost" -> warp.cost().toPlainString();
            default -> EMPTY;
        };
    }

    private String playerwarpsFamily(PlayerRef who, String tail) {
        Optional<PlayerwarpsPlaceholders> seam = contexts.playerwarps();
        if (seam.isEmpty()) {
            return EMPTY;
        }
        PlayerwarpsPlaceholders playerwarps = seam.get();
        return switch (tail) {
            case "count" -> Integer.toString(playerwarps.count(who));
            case "limit" -> {
                int limit = playerwarps.limit(who);
                yield limit < 0 ? unlimited() : Integer.toString(limit);
            }
            case "left" -> {
                int limit = playerwarps.limit(who);
                yield limit < 0 ? unlimited() : Integer.toString(Math.max(0, limit - playerwarps.count(who)));
            }
            case "list" -> {
                List<PlayerwarpsPlaceholders.PlayerWarpView> all = playerwarps.list(who);
                yield all.isEmpty() ? EMPTY : joinPlayerwarpNames(all);
            }
            default -> EMPTY;
        };
    }

    private static String joinPlayerwarpNames(List<PlayerwarpsPlaceholders.PlayerWarpView> warps) {
        StringBuilder names = new StringBuilder();
        for (PlayerwarpsPlaceholders.PlayerWarpView warp : warps) {
            if (names.length() > 0) {
                names.append(", ");
            }
            names.append(warp.name());
        }
        return names.toString();
    }

    private String playerwarpField(PlayerRef who, String tail) {
        Optional<PlayerwarpsPlaceholders> seam = contexts.playerwarps();
        if (seam.isEmpty()) {
            return EMPTY;
        }
        int split = tail.lastIndexOf('_');
        if (split <= 0 || split == tail.length() - 1) {
            return EMPTY;
        }
        String name = tail.substring(0, split);
        String field = tail.substring(split + 1);
        Optional<PlayerwarpsPlaceholders.PlayerWarpView> view = seam.get().find(who, name);
        if (view.isEmpty()) {
            return EMPTY;
        }
        PlayerwarpsPlaceholders.PlayerWarpView warp = view.get();
        return switch (field) {
            case "owner" -> warp.owner();
            case "world" -> warp.world();
            case "x" -> Integer.toString(warp.blockX());
            case "y" -> Integer.toString(warp.blockY());
            case "z" -> Integer.toString(warp.blockZ());
            case "visits" -> Long.toString(warp.visits());
            default -> EMPTY;
        };
    }

    private String messaging(PlayerRef who, boolean online, String key) {
        Optional<MessagingPlaceholders> seam = contexts.messaging();
        if (seam.isEmpty()) {
            return EMPTY;
        }
        MessagingPlaceholders messaging = seam.get();
        return switch (key) {
            case "mail_unread" -> Long.toString(messaging.unreadMail(who));
            case "mail_total" -> Long.toString(messaging.totalMail(who));
            case "ignoring_count" -> Integer.toString(messaging.ignoringCount(who));
            case "reply_target" -> online ? messaging.replyTarget(who).orElse(EMPTY) : EMPTY;
            case "msgtoggle" -> online ? bool(messaging.acceptingMessages(who)) : EMPTY;
            case "socialspy" -> online ? bool(messaging.socialSpy(who)) : EMPTY;
            default -> EMPTY;
        };
    }

    private String staff(PlayerRef who, boolean online, String key) {
        Optional<StaffPlaceholders> seam = contexts.staff();
        if (seam.isEmpty()) {
            return EMPTY;
        }
        StaffPlaceholders staff = seam.get();
        return switch (key) {
            case "mode" -> online ? bool(staff.inStaffMode(who)) : NO;
            case "online", "count" -> Integer.toString(staff.onlineStaffCount());
            default -> EMPTY;
        };
    }

    private String holograms(String key) {
        Optional<HologramsPlaceholders> seam = contexts.holograms();
        if (seam.isEmpty()) {
            return EMPTY;
        }
        return key.equals("count") ? Integer.toString(seam.get().count()) : EMPTY;
    }

    private String communication(PlayerRef who, boolean online, String key) {
        Optional<CommunicationPlaceholders> seam = contexts.communication();
        if (seam.isEmpty()) {
            return key.equals("prefix") || key.equals("suffix") ? "" : EMPTY;
        }
        CommunicationPlaceholders communication = seam.get();
        return switch (key) {
            case "prefix" -> communication.prefix(who, who);
            case "suffix" -> communication.suffix(who, who);
            case "chat_enabled" -> bool(communication.chatEnabled());
            case "broadcasts" -> online ? bool(communication.receivesBroadcasts(who)) : EMPTY;
            default -> EMPTY;
        };
    }

    private String scoreboard(PlayerRef who, boolean online, String key) {
        Optional<ScoreboardPlaceholders> seam = contexts.scoreboard();
        if (seam.isEmpty() || !online) {
            return EMPTY;
        }
        return switch (key) {
            case "visible" -> bool(seam.get().visible(who));
            case "board" -> seam.get().board(who).orElse(EMPTY);
            default -> EMPTY;
        };
    }

    private String bossBar(PlayerRef who, boolean online, String key) {
        Optional<BossBarPlaceholders> seam = contexts.bossBar();
        if (seam.isEmpty() || !online) {
            return EMPTY;
        }
        if (key.startsWith(REMAINING_PREFIX)) {
            return seam.get()
                    .remaining(who, key.substring(REMAINING_PREFIX.length()))
                    .orElse(EMPTY);
        }
        return switch (key) {
            case "visible" -> bool(seam.get().visible(who));
            case "shown" -> {
                List<String> shown = seam.get().shown(who);
                yield shown.isEmpty() ? EMPTY : String.join(", ", shown);
            }
            case "count" -> Integer.toString(seam.get().shown(who).size());
            default -> EMPTY;
        };
    }

    private String tablist(PlayerRef who, boolean online, String key) {
        Optional<TablistPlaceholders> seam = contexts.tablist();
        if (seam.isEmpty() || !online) {
            return EMPTY;
        }
        return switch (key) {
            case "format" -> seam.get().format(who).orElse(EMPTY);
            case "shown" -> bool(seam.get().format(who).isPresent());
            default -> EMPTY;
        };
    }

    private String nametags(PlayerRef who, boolean online, String key) {
        Optional<NametagsPlaceholders> seam = contexts.nametags();
        if (seam.isEmpty() || !online) {
            return EMPTY;
        }
        return switch (key) {
            case "format" -> seam.get().format(who).orElse(EMPTY);
            case "shown" -> bool(seam.get().format(who).isPresent());
            default -> EMPTY;
        };
    }

    private String poses(PlayerRef who, boolean online, String key) {
        Optional<PosesPlaceholders> seam = contexts.poses();
        if (seam.isEmpty() || !online) {
            return EMPTY;
        }
        return switch (key) {
            case "sitting" -> bool(seam.get().sitting(who));
            case "posing" -> bool(seam.get().posing(who));
            case "pose" -> seam.get().pose(who);
            case "toggle" -> seam.get().allowsSitting(who) ? ALLOW : REFUSE;
            default -> EMPTY;
        };
    }

    private String survival(PlayerRef who, String tail) {
        Optional<SurvivalPlaceholders> seam = contexts.survival();
        if (seam.isEmpty()) {
            return EMPTY;
        }
        boolean serverSide = tail.endsWith(ENABLED_SUFFIX);
        String name = serverSide ? tail.substring(0, tail.length() - ENABLED_SUFFIX.length()) : tail;
        SurvivalPlaceholders.Mechanic mechanic = mechanic(name);
        if (mechanic == null) {
            return EMPTY;
        }
        return bool(serverSide ? seam.get().enabled(mechanic) : seam.get().active(who, mechanic));
    }

    private static SurvivalPlaceholders.@Nullable Mechanic mechanic(String name) {
        return switch (name) {
            case "treefeller" -> SurvivalPlaceholders.Mechanic.TREE_FELLER;
            case "veinminer" -> SurvivalPlaceholders.Mechanic.VEINMINER;
            case "farmprotect" -> SurvivalPlaceholders.Mechanic.FARM_PROTECT;
            case "autopickup" -> SurvivalPlaceholders.Mechanic.AUTO_PICKUP;
            case "autosmelt" -> SurvivalPlaceholders.Mechanic.AUTO_SMELT;
            case "autosell" -> SurvivalPlaceholders.Mechanic.AUTO_SELL;
            case "autotool" -> SurvivalPlaceholders.Mechanic.AUTO_TOOL;
            default -> null;
        };
    }

    private String itemworld(PlayerRef who, String tail) {
        Optional<ItemworldPlaceholders> seam = contexts.itemworld();
        if (seam.isEmpty()) {
            return EMPTY;
        }
        ItemworldPlaceholders items = seam.get();
        return switch (tail) {
            case "powertool" -> {
                List<String> bound = items.powertool(who);
                yield bound.isEmpty() ? EMPTY : String.join(", ", bound);
            }
            case "powertool_bound" -> bool(!items.powertool(who).isEmpty());
            case "powertool_count" -> Integer.toString(items.powertool(who).size());
            case "powertool_enabled" -> bool(items.powertoolEnabled(who));
            case "unlimited" -> bool(items.unlimitedPlacement(who));
            default -> EMPTY;
        };
    }

    private String npc(PlayerRef who, String tail) {
        Optional<NpcPlaceholders> seam = contexts.npc();
        if (seam.isEmpty()) {
            return EMPTY;
        }
        NpcPlaceholders npcs = seam.get();
        return switch (tail) {
            case "total" -> Integer.toString(npcs.total());
            case "owned" -> Integer.toString(npcs.owned(who));
            case "limit" ->
                npcs.limit(who).isPresent() ? Integer.toString(npcs.limit(who).getAsInt()) : UNLIMITED;
            case "remaining" -> {
                OptionalInt cap = npcs.limit(who);
                yield cap.isPresent() ? Integer.toString(Math.max(0, cap.getAsInt() - npcs.owned(who))) : UNLIMITED;
            }
            default -> EMPTY;
        };
    }

    private String regions(PlayerRef who, String tail) {
        Optional<RegionsPlaceholders> seam = contexts.regions();
        if (seam.isEmpty()) {
            return EMPTY;
        }
        RegionsPlaceholders regions = seam.get();
        return switch (tail) {
            case "available" -> bool(regions.available());
            case "inside" -> bool(regions.standingIn(who).isPresent());
            case "count" -> Integer.toString(regions.coveringCount(who));
            case "world_count" -> Integer.toString(regions.worldCount(who));
            case "here", "here_priority", "here_owners", "here_members" ->
                regions.standingIn(who)
                        .map(standing -> standing(standing, tail))
                        .orElse(EMPTY);
            case "here_role" -> regions.role(who).orElse(EMPTY);
            default ->
                tail.startsWith("allowed_")
                        ? regions.allowed(who, tail.substring("allowed_".length()))
                                .map(PlaceholderResolver::bool)
                                .orElse(EMPTY)
                        : EMPTY;
        };
    }

    private static String standing(RegionsPlaceholders.Standing standing, String tail) {
        return switch (tail) {
            case "here" -> standing.id();
            case "here_priority" -> Integer.toString(standing.priority());
            case "here_owners" -> standing.owners().isEmpty() ? EMPTY : String.join(", ", standing.owners());
            case "here_members" -> standing.members().isEmpty() ? EMPTY : String.join(", ", standing.members());
            default -> EMPTY;
        };
    }

    private String security(PlayerRef who, String tail) {
        Optional<SecurityPlaceholders> seam = contexts.security();
        if (seam.isEmpty()) {
            return EMPTY;
        }
        return switch (tail) {
            case "verifying" -> bool(seam.get().verifying(who));
            case "enforced" -> bool(seam.get().enforced());
            default -> EMPTY;
        };
    }

    private String villagers(PlayerRef who, boolean online, String key) {
        Optional<VillagersPlaceholders> seam = contexts.villagers();
        if (seam.isEmpty() || !online) {
            return EMPTY;
        }
        return switch (key) {
            case "following" -> Integer.toString(seam.get().following(who));
            case "has_follower" -> bool(seam.get().following(who) > 0);
            default -> EMPTY;
        };
    }

    private String serverTweaks(String key) {
        Optional<ServerTweaksPlaceholders> seam = contexts.serverTweaks();
        if (seam.isEmpty()) {
            return EMPTY;
        }
        return key.equals("brand") ? seam.get().brand().orElse(EMPTY) : EMPTY;
    }

    private String commandControl(PlayerRef who, boolean online, String key) {
        Optional<CommandControlPlaceholders> seam = contexts.commandControl();
        if (seam.isEmpty() || !online || !key.startsWith(COMMANDCONTROL_ALLOWED_PREFIX)) {
            return EMPTY;
        }
        String command = key.substring(COMMANDCONTROL_ALLOWED_PREFIX.length());
        return command.isEmpty() ? EMPTY : bool(seam.get().allowed(who, command));
    }

    private String invrollback(PlayerRef who, String key) {
        Optional<InvrollbackPlaceholders> seam = contexts.invrollback();
        if (seam.isEmpty()) {
            return EMPTY;
        }
        return switch (key) {
            case "last_capture" ->
                seam.get()
                        .lastCapture(who)
                        .map(at -> PlaceholderDurations.compact(Duration.between(at, Instant.now())))
                        .orElse(EMPTY);
            case "last_cause" -> seam.get().lastCause(who).orElse(EMPTY);
            case "captured" -> bool(seam.get().lastCapture(who).isPresent());
            default -> EMPTY;
        };
    }

    private String skin(PlayerRef who, String key) {
        Optional<SkinPlaceholders> seam = contexts.skin();
        if (seam.isEmpty()) {
            return EMPTY;
        }
        return switch (key) {
            case "source" -> seam.get().source(who).orElse(EMPTY);
            case "value" -> seam.get().value(who).orElse(EMPTY);
            case "model" -> seam.get().model(who).orElse(EMPTY);
            case "chosen" -> bool(seam.get().source(who).isPresent());
            default -> EMPTY;
        };
    }

    private String module(String id) {
        return contexts.modules().map(modules -> bool(modules.enabled(id))).orElse(EMPTY);
    }

    private String serverMetric(String tail) {
        Optional<ServerMetricsPlaceholders> seam = contexts.serverMetrics();
        if (seam.isEmpty()) {
            return EMPTY;
        }
        ServerMetricsPlaceholders metrics = seam.get();
        if (tail.startsWith(SERVER_WORLD_PLAYERS_PREFIX)) {
            return worldPlayers(metrics, tail.substring(SERVER_WORLD_PLAYERS_PREFIX.length()));
        }
        if (tail.startsWith(SERVER_WORLD_ENTITIES_PREFIX)) {
            return count(metrics.worldEntities(tail.substring(SERVER_WORLD_ENTITIES_PREFIX.length())));
        }
        if (tail.startsWith(SERVER_WORLD_CHUNKS_PREFIX)) {
            return count(metrics.worldChunks(tail.substring(SERVER_WORLD_CHUNKS_PREFIX.length())));
        }
        if (tail.startsWith(SERVER_WORLD_TIME_FORMATTED_PREFIX)) {
            return worldClock(metrics, tail.substring(SERVER_WORLD_TIME_FORMATTED_PREFIX.length()), true);
        }
        if (tail.startsWith(SERVER_WORLD_TIME_PREFIX)) {
            return worldClock(metrics, tail.substring(SERVER_WORLD_TIME_PREFIX.length()), false);
        }
        if (tail.startsWith(SERVER_WORLD_WEATHER_PREFIX)) {
            return worldWeather(metrics, tail.substring(SERVER_WORLD_WEATHER_PREFIX.length()));
        }
        return switch (tail) {
            case "online" -> Integer.toString(metrics.onlinePlayers());
            case "max_players" -> Integer.toString(metrics.maxPlayers());
            case "version" -> metrics.minecraftVersion();
            case "uptime" -> Long.toString(metrics.uptime().toMinutes());
            case "uptime_formatted" -> PlaceholderDurations.compact(metrics.uptime());
            case "tps" -> tps(metrics, 0);
            case "tps_5m" -> tps(metrics, 1);
            case "tps_15m" -> tps(metrics, 2);
            case "tps_colored" -> tpsColored(metrics);
            case "ram_used" -> Long.toString(metrics.ramUsedMb());
            case "ram_max" -> Long.toString(metrics.ramMaxMb());
            case "ram_free" -> Long.toString(metrics.ramFreeMb());
            case "name" -> metrics.name();
            case "motd" -> metrics.motd();
            case "worlds" -> Integer.toString(metrics.worlds());
            case "time" -> CLOCK.format(LocalTime.now(ZoneId.systemDefault()));
            case "date" -> DAY.format(LocalDate.now(ZoneId.systemDefault()));
            default -> EMPTY;
        };
    }

    private static String count(java.util.OptionalInt found) {
        return found.isPresent() ? Integer.toString(found.getAsInt()) : EMPTY;
    }

    private static String worldClock(ServerMetricsPlaceholders metrics, String world, boolean formatted) {
        if (world.isBlank()) {
            return EMPTY;
        }
        return metrics.worldSky(world)
                .map(sky -> formatted ? clockTime(sky.time()) : Long.toString(sky.time()))
                .orElse(EMPTY);
    }

    private static String worldWeather(ServerMetricsPlaceholders metrics, String world) {
        if (world.isBlank()) {
            return EMPTY;
        }
        return metrics.worldSky(world)
                .map(above -> sky(above.storming(), above.thundering()))
                .orElse(EMPTY);
    }

    private static String sky(boolean storming, boolean thundering) {
        if (thundering) {
            return "thunder";
        }
        return storming ? "rain" : "clear";
    }

    private static String tps(ServerMetricsPlaceholders metrics, int window) {
        return decimal(clampTps(metrics.tps()[window]));
    }

    private static String tpsColored(ServerMetricsPlaceholders metrics) {
        double value = clampTps(metrics.tps()[0]);
        String colour = value >= 18.0 ? "green" : value >= 15.0 ? "yellow" : "red";
        return "<" + colour + ">" + decimal(value) + "</" + colour + ">";
    }

    private static double clampTps(double value) {
        return Math.min(20.0, value);
    }

    private static String worldPlayers(ServerMetricsPlaceholders metrics, String world) {
        if (world.isBlank()) {
            return EMPTY;
        }
        OptionalInt count = metrics.worldPlayers(world);
        return count.isPresent() ? Integer.toString(count.getAsInt()) : EMPTY;
    }

    private String votes(PlayerRef who, String tail) {
        Optional<VotePlaceholders> seam = contexts.vote();
        if (seam.isEmpty()) {
            return EMPTY;
        }
        VotePlaceholders vote = seam.get();

        if (tail.startsWith(VOTES_TOP_PREFIX)) {
            String rest = tail.substring(VOTES_TOP_PREFIX.length());
            List<String> parts = List.of(rest.split("_", 3));
            if (parts.size() != 3) {
                return EMPTY;
            }
            VotePeriod period = parsePeriod(parts.get(0));
            if (period == null) {
                return EMPTY;
            }
            int rank;
            try {
                rank = Integer.parseInt(parts.get(1));
            } catch (NumberFormatException ignored) {
                return EMPTY;
            }
            String field = parts.get(2);
            Optional<VoteRanking> row = vote.topAt(period, rank);
            if (row.isEmpty()) {
                return EMPTY;
            }
            VoteRanking ranking = row.get();
            return switch (field) {
                case "name" -> ranking.player().name();
                case "votes" -> Long.toString(ranking.votes());
                default -> EMPTY;
            };
        }

        if (tail.startsWith(VOTES_POSITION_PREFIX)) {
            String periodName = tail.substring(VOTES_POSITION_PREFIX.length());
            VotePeriod period = parsePeriod(periodName);
            if (period == null) {
                return EMPTY;
            }
            OptionalInt pos = vote.positionOf(who, period);
            return pos.isPresent() ? Integer.toString(pos.getAsInt()) : EMPTY;
        }

        if (tail.startsWith(VOTES_STREAK_PREFIX)) {
            String field = tail.substring(VOTES_STREAK_PREFIX.length());
            return switch (field) {
                case "current" -> Long.toString(vote.currentStreak(who));
                case "best" -> Long.toString(vote.bestStreak(who));
                default -> EMPTY;
            };
        }

        VotePeriod period = parsePeriod(tail);
        if (period == null) {
            return EMPTY;
        }
        return Long.toString(vote.countFor(who, period));
    }

    private static @Nullable VotePeriod parsePeriod(String periodName) {
        return switch (periodName) {
            case "daily" -> VotePeriod.DAILY;
            case "weekly" -> VotePeriod.WEEKLY;
            case "monthly" -> VotePeriod.MONTHLY;
            case "alltime" -> VotePeriod.ALLTIME;
            default -> null;
        };
    }

    private String voteparty(String subKey) {
        Optional<VotePlaceholders> seam = contexts.vote();
        if (seam.isEmpty()) {
            return EMPTY;
        }
        VotePlaceholders vote = seam.get();
        int count = vote.partyCount();
        int threshold = vote.partyThreshold();
        return switch (subKey) {
            case "current" -> Integer.toString(count);
            case "required" -> Integer.toString(threshold);
            case "remaining" -> Integer.toString(Math.max(0, threshold - count));
            default -> EMPTY;
        };
    }

    private String teleport(PlayerRef who, boolean online, String key) {
        Optional<TeleportPlaceholders> seam = contexts.teleport();
        if (seam.isEmpty()) {
            return EMPTY;
        }
        TeleportPlaceholders teleport = seam.get();
        return switch (key) {
            case "cooldown_remaining" -> remainingSeconds(teleport.cooldownRemaining(who));
            case "cooldown_remaining_formatted" -> remainingFormatted(teleport.cooldownRemaining(who));
            case "warmup_remaining" -> online ? remainingSeconds(teleport.warmupRemaining(who)) : EMPTY;
            case "warmup_remaining_formatted" -> online ? remainingFormatted(teleport.warmupRemaining(who)) : EMPTY;
            case "back_available" -> bool(teleport.backLocation(who).isPresent());
            case "back_world" ->
                teleport.backLocation(who)
                        .map(TeleportPlaceholders.BackView::world)
                        .orElse(EMPTY);
            case "back_x" -> backCoordinate(teleport.backLocation(who), TeleportPlaceholders.BackView::blockX);
            case "back_y" -> backCoordinate(teleport.backLocation(who), TeleportPlaceholders.BackView::blockY);
            case "back_z" -> backCoordinate(teleport.backLocation(who), TeleportPlaceholders.BackView::blockZ);
            case "tpa_incoming" -> online ? Integer.toString(teleport.incomingRequests(who)) : EMPTY;
            case "tpa_pending" -> online ? bool(teleport.hasOutgoingRequest(who)) : EMPTY;
            case "accepting" -> online ? bool(teleport.acceptingRequests(who)) : EMPTY;
            default -> EMPTY;
        };
    }

    private static String backCoordinate(
            Optional<TeleportPlaceholders.BackView> back,
            java.util.function.ToIntFunction<TeleportPlaceholders.BackView> field) {
        return back.map(view -> Integer.toString(field.applyAsInt(view))).orElse(EMPTY);
    }

    private static String remainingSeconds(Optional<Duration> remaining) {
        return Long.toString(remaining.map(d -> Math.max(0, d.toSeconds())).orElse(0L));
    }

    private static String remainingFormatted(Optional<Duration> remaining) {
        return remaining.map(PlaceholderDurations::compact).orElse(PlaceholderDurations.compact(Duration.ZERO));
    }

    private String moderation(PlayerRef who, String key) {
        Optional<ModerationPlaceholders> seam = contexts.moderation();
        if (seam.isEmpty()) {
            return NO;
        }
        ModerationPlaceholders moderation = seam.get();
        return key.equals("muted") ? muted(moderation.muted(who)) : bool(moderation.isJailed(who));
    }

    private String moderationFamily(PlayerRef who, String tail) {
        Optional<ModerationPlaceholders> seam = contexts.moderation();
        if (seam.isEmpty()) {
            return isBooleanModerationKey(tail) ? NO : EMPTY;
        }
        ModerationPlaceholders moderation = seam.get();
        return switch (tail) {
            case "banned" -> bool(moderation.activeBan(who).isPresent());
            case "muted" -> muted(moderation.muted(who));
            case "jailed" -> bool(moderation.isJailed(who));
            case "frozen" -> bool(moderation.isFrozen(who));
            case "warns" -> Integer.toString(moderation.warnCount(who));
            case "ban_reason" -> sanctionField(moderation.activeBan(who), Sanction.REASON, false);
            case "ban_issuer" -> sanctionField(moderation.activeBan(who), Sanction.ISSUER, false);
            case "ban_remaining" -> sanctionField(moderation.activeBan(who), Sanction.REMAINING, false);
            case "ban_remaining_formatted" -> sanctionField(moderation.activeBan(who), Sanction.REMAINING, true);
            case "mute_reason" -> sanctionField(moderation.activeMute(who), Sanction.REASON, false);
            case "mute_issuer" -> sanctionField(moderation.activeMute(who), Sanction.ISSUER, false);
            case "mute_remaining" -> sanctionField(moderation.activeMute(who), Sanction.REMAINING, false);
            case "mute_remaining_formatted" -> sanctionField(moderation.activeMute(who), Sanction.REMAINING, true);
            case "jail_name" ->
                moderation
                        .activeJail(who)
                        .map(ModerationPlaceholders.JailView::jail)
                        .orElse(EMPTY);
            case "jail_reason" ->
                moderation
                        .activeJail(who)
                        .map(ModerationPlaceholders.JailView::reason)
                        .orElse(EMPTY);
            case "jail_issuer" ->
                moderation
                        .activeJail(who)
                        .map(ModerationPlaceholders.JailView::issuer)
                        .orElse(EMPTY);
            case "jail_remaining" -> jailField(moderation.activeJail(who), false);
            case "jail_remaining_formatted" -> jailField(moderation.activeJail(who), true);
            case "jail_online_only" ->
                moderation.activeJail(who).map(jail -> bool(jail.onlineOnly())).orElse(NO);
            default -> EMPTY;
        };
    }

    private static boolean isBooleanModerationKey(String tail) {
        return switch (tail) {
            case "banned", "muted", "jailed", "frozen" -> true;
            default -> false;
        };
    }

    private enum Sanction {
        REASON,
        ISSUER,
        REMAINING
    }

    private static String sanctionField(
            Optional<ModerationPlaceholders.SanctionView> view, Sanction field, boolean formatted) {
        if (view.isEmpty()) {
            return EMPTY;
        }
        ModerationPlaceholders.SanctionView active = view.get();
        return switch (field) {
            case REASON -> active.reason();
            case ISSUER -> active.issuer();
            case REMAINING -> sanctionRemaining(active.remaining(), formatted);
        };
    }

    private static String jailField(Optional<ModerationPlaceholders.JailView> view, boolean formatted) {
        return view.map(jail -> sanctionRemaining(jail.remaining(), formatted)).orElse(EMPTY);
    }

    private static String sanctionRemaining(Optional<Duration> remaining, boolean formatted) {
        if (remaining.isEmpty()) {
            return "permanent";
        }
        Duration left = remaining.get();
        return formatted ? PlaceholderDurations.compact(left) : Long.toString(Math.max(0, left.toSeconds()));
    }

    private static String baltopPosition(OptionalInt position) {
        return position.isPresent() ? Integer.toString(position.getAsInt()) : EMPTY;
    }

    private static String plainAmount(Money money) {
        return money.amount().toPlainString();
    }

    private static String bool(boolean value) {
        return value ? YES : NO;
    }

    private static String muted(MuteAnswer answer) {
        return switch (answer) {
            case MUTED -> YES;
            case NOT_MUTED -> NO;
            case UNKNOWN -> EMPTY;
        };
    }

    private static String decimal(double value) {
        return new java.math.BigDecimal(value)
                .setScale(2, java.math.RoundingMode.HALF_UP)
                .stripTrailingZeros()
                .toPlainString();
    }

    private static String unlimited() {
        return "∞";
    }
}
