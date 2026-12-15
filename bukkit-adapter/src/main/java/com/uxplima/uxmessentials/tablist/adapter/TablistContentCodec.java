package com.uxplima.uxmessentials.tablist.adapter;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

import com.uxplima.uxmessentials.shared.adapter.outbound.hud.AnimationDef;
import com.uxplima.uxmessentials.shared.adapter.outbound.hud.RefreshCadence;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.display.ConditionParser;
import com.uxplima.uxmessentials.shared.display.DisplayCondition;
import com.uxplima.uxmessentials.tablist.domain.TablistContent;
import com.uxplima.uxmessentials.tablist.domain.TablistFiller;
import com.uxplima.uxmessentials.tablist.domain.TablistFormat;
import com.uxplima.uxmessentials.tablist.domain.TablistFormatConfig;
import com.uxplima.uxmessentials.tablist.domain.TablistLayout;
import com.uxplima.uxmessentials.tablist.domain.TablistRosterGroup;
import com.uxplima.uxmessentials.tablist.domain.TablistSkinSource;
import com.uxplima.uxmessentials.tablist.domain.TablistSlotRange;
import org.jspecify.annotations.NullMarked;
import org.spongepowered.configurate.ConfigurationNode;

@NullMarked
final class TablistContentCodec {

    private static final long DEFAULT_REFRESH_TICKS = 20L;

    private static final String DEFAULT_GROUP_TEXT = "{player}";

    private static final long MILLIS_PER_TICK = 50L;

    private TablistContentCodec() {}

    record Parsed(TablistFormatConfig formats, List<AnimationDef> animations, Duration refreshInterval) {
        Parsed {
            Objects.requireNonNull(formats, "formats");
            animations = List.copyOf(Objects.requireNonNull(animations, "animations"));
            Objects.requireNonNull(refreshInterval, "refreshInterval");
        }

        static Parsed inert() {
            return new Parsed(
                    TablistFormatConfig.empty(), List.of(), Duration.ofMillis(DEFAULT_REFRESH_TICKS * MILLIS_PER_TICK));
        }
    }

    static Parsed read(ConfigurationNode root, Logger log) {
        Objects.requireNonNull(log, "log");
        if (root.virtual() || root.empty()) {
            return Parsed.inert();
        }
        List<AnimationDef> animations = AnimationDef.parseAll(root.node("animations"), log);
        ConfigurationNode formats = root.node("formats");
        if (!formats.virtual() && formats.isMap()) {
            return new Parsed(readFormats(formats, log), animations, refreshInterval(root.node("refresh-ticks")));
        }
        Parsed single = readSingleFormat(root.node("tablist"));
        return new Parsed(
                single.formats(), animations, RefreshCadence.resolve(root, root.node("tablist"), "tablist", log));
    }

    private static TablistFormatConfig readFormats(ConfigurationNode formats, Logger log) {
        List<TablistFormat> parsed = new ArrayList<>();
        for (Map.Entry<Object, ? extends ConfigurationNode> entry :
                formats.childrenMap().entrySet()) {
            readFormat(String.valueOf(entry.getKey()), entry.getValue(), log).ifPresent(parsed::add);
        }
        parsed.sort(Comparator.comparing(TablistFormat::name));
        return new TablistFormatConfig(parsed);
    }

    private static Optional<TablistFormat> readFormat(String name, ConfigurationNode node, Logger log) {
        if (node.virtual() || !node.isMap()) {
            return Optional.empty();
        }
        TablistContent content = tablistContent(node);
        Optional<String> nameFormat = optionalString(node.node("name-format"));
        OptionalInt sortOrder = sortOrder(node.node("sort-order"));
        Optional<TablistSkinSource> skin = skinSource(node.node("skin"));
        boolean suppressRealPlayers = node.node("suppress-real-players").getBoolean(false);
        TablistLayout layout = layout(node.node("layout"), name, suppressRealPlayers, log);
        if (content.isBlank()
                && nameFormat.isEmpty()
                && sortOrder.isEmpty()
                && skin.isEmpty()
                && layout.isEmpty()
                && !suppressRealPlayers) {
            return Optional.empty();
        }
        DisplayCondition condition =
                ConditionParser.parse(node.node("condition").getString());
        int priority = node.node("priority").getInt(0);
        return Optional.of(new TablistFormat(
                name, condition, priority, content, nameFormat, sortOrder, skin, layout, suppressRealPlayers));
    }

    private static TablistLayout layout(
            ConfigurationNode node, String formatName, boolean suppressRealPlayers, Logger log) {
        if (node.virtual() || !node.isMap()) {
            return TablistLayout.empty();
        }
        TablistLayout.Direction direction = direction(node.node("direction"));
        int rows = node.node("rows").getInt(TablistLayout.DEFAULT_GRID_ROWS);
        if (rows <= 0) {
            rows = TablistLayout.DEFAULT_GRID_ROWS;
        }
        boolean exact = node.node("exact").getBoolean(false);
        if (exact && !suppressRealPlayers) {
            log.warn("tablist_exact_layout_disabled format={} reason=suppress-real-players-required", formatName);
            exact = false;
        }
        if (exact && TablistLayout.COLUMNS * rows > TablistLayout.MAX_EXACT_SLOTS) {
            log.warn(
                    "tablist_exact_layout_rows_reset format={} rows={} max-slots={}",
                    formatName,
                    rows,
                    TablistLayout.MAX_EXACT_SLOTS);
            rows = TablistLayout.DEFAULT_GRID_ROWS;
        }
        int capacity = TablistLayout.COLUMNS * rows;
        List<TablistFiller> fillers = fillers(node.node("fillers"), formatName, capacity, exact, log);
        List<TablistRosterGroup> groups = groups(node.node("groups"), formatName, capacity, exact, log);
        Optional<TablistSkinSource> skin = skinSource(node.node("skin"));
        if (fillers.isEmpty() && groups.isEmpty() && !exact) {
            return TablistLayout.empty();
        }
        TablistLayout layout = new TablistLayout(fillers, groups, skin, direction, rows, exact);
        if (groups.isEmpty()) {
            return layout;
        }
        try {
            layout.design(formatName);
            return layout;
        } catch (IllegalArgumentException rejected) {
            log.warn(
                    "tablist_roster_groups_dropped format={} reason={}",
                    formatName,
                    String.valueOf(rejected.getMessage()));
            return new TablistLayout(fillers, direction, rows, exact);
        }
    }

    private static List<TablistRosterGroup> groups(
            ConfigurationNode node, String formatName, int capacity, boolean exact, Logger log) {
        if (node.virtual() || !node.isList()) {
            return List.of();
        }
        if (!exact) {
            log.warn("tablist_roster_groups_disabled format={} reason=exact-grid-required", formatName);
            return List.of();
        }
        List<TablistRosterGroup> parsed = new ArrayList<>();
        Set<String> seenIds = new LinkedHashSet<>();
        for (ConfigurationNode child : node.childrenList()) {
            group(child, formatName, capacity, seenIds, log).ifPresent(parsed::add);
        }
        return parsed;
    }

    private static Optional<TablistRosterGroup> group(
            ConfigurationNode node, String formatName, int capacity, Set<String> seenIds, Logger log) {
        String id = node.node("id").getString("").trim();
        if (id.isEmpty()) {
            log.warn("tablist_roster_group_skipped format={} reason=blank-id", formatName);
            return Optional.empty();
        }
        if (!seenIds.add(id)) {
            log.warn("tablist_roster_group_skipped format={} group={} reason=duplicate-id", formatName, id);
            return Optional.empty();
        }
        List<TablistSlotRange> ranges = ranges(node.node("slots"), formatName, id, capacity, log);
        if (ranges.isEmpty()) {
            log.warn("tablist_roster_group_skipped format={} group={} reason=no-slots", formatName, id);
            return Optional.empty();
        }
        String text = node.node("text").getString(DEFAULT_GROUP_TEXT);
        DisplayCondition condition =
                ConditionParser.parse(node.node("condition").getString());
        return Optional.of(new TablistRosterGroup(id, ranges, condition, text));
    }

    private static List<TablistSlotRange> ranges(
            ConfigurationNode node, String formatName, String groupId, int capacity, Logger log) {
        List<TablistSlotRange> parsed = new ArrayList<>();
        for (String source : strings(node)) {
            try {
                TablistSlotRange range = TablistSlotRange.parse(source);
                if (range.last() > capacity) {
                    log.warn(
                            "tablist_roster_range_skipped format={} group={} range={} reason=out-of-grid capacity={}",
                            formatName,
                            groupId,
                            source,
                            capacity);
                    continue;
                }
                parsed.add(range);
            } catch (IllegalArgumentException rejected) {
                log.warn(
                        "tablist_roster_range_skipped format={} group={} range={} reason=unreadable",
                        formatName,
                        groupId,
                        source);
            }
        }
        return parsed;
    }

    private static List<TablistFiller> fillers(
            ConfigurationNode node, String formatName, int capacity, boolean allowBlank, Logger log) {
        if (node.virtual() || !node.isList()) {
            return List.of();
        }
        List<TablistFiller> parsed = new ArrayList<>();
        Set<Integer> seenSlots = new LinkedHashSet<>();
        for (ConfigurationNode child : node.childrenList()) {
            filler(child, formatName, capacity, allowBlank, seenSlots, log).ifPresent(parsed::add);
        }
        return parsed;
    }

    private static Optional<TablistFiller> filler(
            ConfigurationNode node,
            String formatName,
            int capacity,
            boolean allowBlank,
            Set<Integer> seenSlots,
            Logger log) {
        int slot = node.node("slot").getInt(0);
        String text = node.node("text").getString("");
        if (slot <= 0 || (!allowBlank && text.isBlank())) {
            log.warn("tablist_filler_skipped format={} slot={} reason=invalid-slot-or-text", formatName, slot);
            return Optional.empty();
        }
        if (slot > capacity) {
            log.warn(
                    "tablist_filler_skipped format={} slot={} reason=slot-out-of-grid capacity={}",
                    formatName,
                    slot,
                    capacity);
            return Optional.empty();
        }
        if (!seenSlots.add(slot)) {
            log.warn("tablist_filler_skipped format={} slot={} reason=duplicate-slot", formatName, slot);
            return Optional.empty();
        }
        return Optional.of(new TablistFiller(slot, text, skinSource(node.node("skin"))));
    }

    private static TablistLayout.Direction direction(ConfigurationNode node) {
        String raw = node.getString("");
        for (TablistLayout.Direction direction : TablistLayout.Direction.values()) {
            if (direction.name().equalsIgnoreCase(raw.trim())) {
                return direction;
            }
        }
        return TablistLayout.Direction.COLUMNS;
    }

    private static Parsed readSingleFormat(ConfigurationNode tab) {
        Duration interval = refreshInterval(tab.node("refresh-ticks"));
        TablistContent content = tablistContent(tab);
        if (content.isBlank()) {
            return new Parsed(TablistFormatConfig.empty(), List.of(), interval);
        }
        TablistFormat single = new TablistFormat(
                "default", DisplayCondition.always(), 0, content, Optional.empty(), OptionalInt.empty());
        return new Parsed(new TablistFormatConfig(List.of(single)), List.of(), interval);
    }

    private static TablistContent tablistContent(ConfigurationNode node) {
        return new TablistContent(
                strings(node.node("header")),
                strings(node.node("footer")),
                refreshInterval(node.node("refresh-ticks")),
                worldBlacklist(node.node("world-blacklist")));
    }

    private static Optional<TablistSkinSource> skinSource(ConfigurationNode node) {
        String raw = node.getString("");
        if (raw.isBlank()) {
            return Optional.empty();
        }
        String value = raw.trim();
        if (value.startsWith("player:")) {
            String name = value.substring("player:".length()).trim();
            return name.isBlank() ? Optional.empty() : Optional.of(new TablistSkinSource.PlayerName(name));
        }
        if (value.startsWith("texture:")) {
            return texture(value.substring("texture:".length()));
        }
        return Optional.empty();
    }

    private static Optional<TablistSkinSource> texture(String body) {
        int split = body.indexOf(':');
        String value = (split < 0 ? body : body.substring(0, split)).trim();
        if (value.isBlank()) {
            return Optional.empty();
        }
        Optional<String> signature = split < 0
                ? Optional.empty()
                : Optional.of(body.substring(split + 1).trim()).filter(s -> !s.isBlank());
        return Optional.of(new TablistSkinSource.Texture(value, signature));
    }

    private static OptionalInt sortOrder(ConfigurationNode node) {
        if (node.virtual()) {
            return OptionalInt.empty();
        }
        int order = node.getInt(0);
        return order > 0 ? OptionalInt.of(order) : OptionalInt.empty();
    }

    private static Duration refreshInterval(ConfigurationNode node) {
        return RefreshCadence.of(node);
    }

    private static Set<String> worldBlacklist(ConfigurationNode node) {
        return new LinkedHashSet<>(strings(node));
    }

    private static List<String> strings(ConfigurationNode node) {
        if (node.virtual() || !node.isList()) {
            return List.of();
        }
        List<String> values = new ArrayList<>();
        for (ConfigurationNode child : node.childrenList()) {
            String value = child.getString();
            if (value != null) {
                values.add(value);
            }
        }
        return List.copyOf(values);
    }

    private static Optional<String> optionalString(ConfigurationNode node) {
        String value = node.getString("");
        return value.isBlank() ? Optional.empty() : Optional.of(value);
    }
}
