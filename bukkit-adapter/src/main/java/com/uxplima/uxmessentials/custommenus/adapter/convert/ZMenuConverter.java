package com.uxplima.uxmessentials.custommenus.adapter.convert;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

import org.jspecify.annotations.Nullable;
import org.spongepowered.configurate.CommentedConfigurationNode;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.hocon.HoconConfigurationLoader;
import org.spongepowered.configurate.serialize.SerializationException;
import org.spongepowered.configurate.yaml.YamlConfigurationLoader;

public final class ZMenuConverter {

    private static final int SLOTS_PER_ROW = 9;

    private static final int MAX_ROWS = 6;

    private static final int DEFAULT_ROWS = 6;

    private static final Pattern HEX_COLOUR = Pattern.compile("#[0-9a-fA-F]{6}");

    private static final String LEGACY_COLOUR_WARNING =
            "menu uses legacy '&' or '#rrggbb' colour codes; they still render, but consider moving them to MiniMessage";

    public ConversionResult convert(String zMenuYaml) {
        Objects.requireNonNull(zMenuYaml, "zMenuYaml");
        ConfigurationNode source = parseYaml(zMenuYaml);
        List<String> warnings = new ArrayList<>();
        HoconConfigurationLoader loader = HoconConfigurationLoader.builder().build();
        CommentedConfigurationNode spec = loader.createNode();
        buildSpec(source, spec, warnings);
        return new ConversionResult(render(spec), List.copyOf(warnings));
    }

    private void buildSpec(ConfigurationNode source, CommentedConfigurationNode spec, List<String> warnings) {
        try {
            spec.node("title").set(source.node("name").getString(""));
            spec.node("rows").set(rows(source, warnings));
            buildItems(source.node("items"), spec.node("items"), warnings);
        } catch (SerializationException failure) {
            throw new IllegalStateException("failed to build converted menu spec", failure);
        }
    }

    private int rows(ConfigurationNode source, List<String> warnings) {
        ConfigurationNode size = source.node("size");
        if (size.virtual() || size.isNull()) {
            return DEFAULT_ROWS;
        }
        int declared = size.getInt(DEFAULT_ROWS * SLOTS_PER_ROW);
        if (declared > MAX_ROWS * SLOTS_PER_ROW) {
            warnings.add("size " + declared + " exceeds a chest maximum; clamped to " + MAX_ROWS + " rows");
        }
        return Math.max(1, Math.min(MAX_ROWS, declared / SLOTS_PER_ROW));
    }

    private void buildItems(ConfigurationNode items, CommentedConfigurationNode out, List<String> warnings)
            throws SerializationException {
        for (Map.Entry<Object, ? extends ConfigurationNode> entry :
                items.childrenMap().entrySet()) {
            String id = String.valueOf(entry.getKey());
            ConfigurationNode item = entry.getValue();
            if (isPattern(item)) {
                warnings.add("item '" + id + "' uses a zMenu pattern; convert the pattern manually");
                continue;
            }
            buildItem(id, item, out.node(id), warnings);
        }
    }

    private static boolean isPattern(ConfigurationNode item) {
        ConfigurationNode pattern = item.node("pattern");
        return !pattern.virtual() && !pattern.isNull();
    }

    private void buildItem(String id, ConfigurationNode item, CommentedConfigurationNode out, List<String> warnings)
            throws SerializationException {
        ConfigurationNode block = item.node("item");
        writeItemBlock(block, out, warnings);
        if (!block.node("amount").virtual()) {
            out.node("decor", "amount").set(block.node("amount").getInt(1));
        }
        writeSlots(item, out);
        if (!item.node("priority").virtual()) {
            out.node("priority").set(item.node("priority").getInt(0));
        }
        if (!item.node("buttons").virtual() && !item.node("buttons").isNull()) {
            warnings.add("item '" + id + "' has zMenu sub-buttons; only its default appearance was converted");
        }
        buildDefaultActions(item.node("actions"), out, warnings);
        buildClickRequirements(item.node("click-requirement"), out, warnings);
    }

    private void writeItemBlock(ConfigurationNode block, CommentedConfigurationNode out, List<String> warnings)
            throws SerializationException {
        setIfPresent(
                block.node("material"),
                out.node("material"),
                block.node("material").getString(""));
        setIfPresent(block.node("name"), out.node("name"), block.node("name").getString(""));
        List<String> lore = stringList(block.node("lore"));
        if (!lore.isEmpty()) {
            out.node("lore").set(lore);
        }
        warnLegacyOnce(block.node("name").getString(""), lore, warnings);
    }

    private void warnLegacyOnce(String name, List<String> lore, List<String> warnings) {
        boolean legacy = hasLegacy(name) || lore.stream().anyMatch(ZMenuConverter::hasLegacy);
        if (legacy && !warnings.contains(LEGACY_COLOUR_WARNING)) {
            warnings.add(LEGACY_COLOUR_WARNING);
        }
    }

    private static boolean hasLegacy(String line) {
        return line.contains("&") || HEX_COLOUR.matcher(line).find();
    }

    private void writeSlots(ConfigurationNode item, CommentedConfigurationNode out) throws SerializationException {
        ConfigurationNode slots = item.node("slots");
        if (!slots.virtual() && !slots.isNull()) {
            out.node("slots").set(slots.isList() ? stringList(slots) : List.of(slots.getString("")));
            return;
        }
        ConfigurationNode slot = item.node("slot");
        if (!slot.virtual() && !slot.isNull()) {
            out.node("slots").set(List.of(String.valueOf(slot.getInt(0))));
        }
    }

    private void buildDefaultActions(ConfigurationNode actions, CommentedConfigurationNode out, List<String> warnings)
            throws SerializationException {
        if (actions.virtual() || actions.isNull()) {
            return;
        }
        List<String> refs = mapActions(actions, warnings);
        if (!refs.isEmpty()) {
            out.node("click", "any", "actions").set(refs);
        }
    }

    private void buildClickRequirements(
            ConfigurationNode clickReq, CommentedConfigurationNode out, List<String> warnings)
            throws SerializationException {
        if (clickReq.virtual() || clickReq.isNull()) {
            return;
        }
        for (ConfigurationNode block : clickReq.childrenMap().values()) {
            applyClickRequirement(block, out, warnings);
        }
    }

    private void applyClickRequirement(ConfigurationNode block, CommentedConfigurationNode out, List<String> warnings)
            throws SerializationException {
        List<String> conditions = mapRequirements(block.node("requirements"), block.node("requirement"), warnings);
        List<String> success = mapActions(block.node("success"), warnings);
        List<String> deny = mapActions(block.node("deny"), warnings);
        int minimum = block.node("minimumRequirement")
                .getInt(block.node("minimum-requirement").getInt(0));
        for (String gesture : gestures(block.node("clicks"), warnings)) {
            writeGesture(out.node("click", gesture), success, conditions, deny, minimum);
        }
    }

    private void writeGesture(
            CommentedConfigurationNode node,
            List<String> actions,
            List<String> conditions,
            List<String> deny,
            int minimum)
            throws SerializationException {
        List<String> mergedActions = merge(stringList(node.node("actions")), actions);
        if (!mergedActions.isEmpty()) {
            node.node("actions").set(mergedActions);
        }
        if (!conditions.isEmpty()) {
            node.node("requirements").set(conditions);
        }
        List<String> mergedDeny = merge(stringList(node.node("deny")), deny);
        if (!mergedDeny.isEmpty()) {
            node.node("deny").set(mergedDeny);
        }
        if (minimum > 0) {
            node.node("minimum").set(minimum);
        }
    }

    private List<String> gestures(ConfigurationNode clicksNode, List<String> warnings) {
        List<String> clicks = stringList(clicksNode);
        if (clicks.isEmpty()) {
            return List.of("any");
        }
        List<String> result = new ArrayList<>();
        for (String click : clicks) {
            String gesture = gestureFor(click);
            if (gesture == null) {
                warnings.add("skipped unknown click type '" + click + "'");
            } else if (!result.contains(gesture)) {
                result.add(gesture);
            }
        }
        return result;
    }

    private static @Nullable String gestureFor(String click) {
        return switch (click.strip().toUpperCase(Locale.ROOT)) {
            case "ALL", "" -> "any";
            case "LEFT", "LEFT_CLICK" -> "left";
            case "RIGHT", "RIGHT_CLICK" -> "right";
            case "SHIFT_LEFT", "SHIFT_LEFT_CLICK" -> "shift_left";
            case "SHIFT_RIGHT", "SHIFT_RIGHT_CLICK" -> "shift_right";
            case "MIDDLE", "MIDDLE_CLICK" -> "middle";
            default -> null;
        };
    }

    private List<String> mapActions(ConfigurationNode actions, List<String> warnings) {
        List<String> refs = new ArrayList<>();
        for (ConfigurationNode action : actions.childrenList()) {
            refs.addAll(mapAction(action, warnings));
        }
        return refs;
    }

    private List<String> mapAction(ConfigurationNode action, List<String> warnings) {
        String type = action.node("type").getString("").strip().toLowerCase(Locale.ROOT);
        return switch (canonicalType(type)) {
            case "message" -> prefixEach("message", firstList(action.node("messages"), action.node("message")));
            case "broadcast" -> prefixEach("broadcast", firstList(action.node("messages"), action.node("message")));
            case "console" -> prefixEach("console", firstList(action.node("commands"), action.node("command")));
            case "player" -> prefixEach("command", firstList(action.node("commands"), action.node("command")));
            case "data" -> dataRefs(action, warnings);
            case "refresh" -> List.of("refresh");
            case "inventory" -> openRef(action);
            case "connect" -> List.of("connect:" + serverName(action));
            case "sound" ->
                List.of("sound:" + action.node("sound").getString("").strip());
            case "close" -> List.of("close");
            default -> unknownAction(action, type, warnings);
        };
    }

    private static String canonicalType(String type) {
        return switch (type) {
            case "message", "messages" -> "message";
            case "broadcast" -> "broadcast";
            case "console",
                    "console_command",
                    "console_commands",
                    "console command",
                    "console commands",
                    "console-command",
                    "console-commands",
                    "command",
                    "commands" -> "console";
            case "player",
                    "player_command",
                    "player_commands",
                    "player command",
                    "player commands",
                    "player-command",
                    "player-commands" -> "player";
            case "data" -> "data";
            case "refresh", "refresh-inventory", "refresh_inventory", "refresh inventory", "ri" -> "refresh";
            case "inventory", "inv" -> "inventory";
            case "connect" -> "connect";
            case "sound" -> "sound";
            case "close" -> "close";
            default -> type;
        };
    }

    private List<String> dataRefs(ConfigurationNode action, List<String> warnings) {
        String operation = action.node("action").getString("SET").strip().toUpperCase(Locale.ROOT);
        String key = action.node("key").getString("").strip();
        String value = action.node("value").getString("");
        String resolved = action.node("math").getBoolean(false) ? "{math:" + value + "}" : value;
        String id = dataActionId(operation);
        if (id == null) {
            warnings.add("skipped a data action with unknown operation '" + operation + "'");
            return List.of();
        }
        return id.equals("data-remove") ? List.of(id + ":" + key) : List.of(id + ":" + key + " " + resolved);
    }

    private static @Nullable String dataActionId(String operation) {
        return switch (operation) {
            case "ADD" -> "data-add";
            case "SUBTRACT", "SUB" -> "data-sub";
            case "SET" -> "data-set";
            case "REMOVE" -> "data-remove";
            default -> null;
        };
    }

    private static List<String> openRef(ConfigurationNode action) {
        String inventory = action.node("inventory").getString("").strip();
        return inventory.isEmpty() ? List.of() : List.of("open:" + inventory);
    }

    private static String serverName(ConfigurationNode action) {
        String server = action.node("server").getString("").strip();
        return server.isEmpty() ? action.node("bungee").getString("hub").strip() : server;
    }

    private List<String> unknownAction(ConfigurationNode action, String type, List<String> warnings) {
        List<String> commands = firstList(action.node("commands"), action.node("command"));
        if (!commands.isEmpty()) {
            warnings.add("unknown action type '" + type + "' converted to console commands; verify it");
            return prefixEach("console", commands);
        }
        warnings.add("skipped unknown action type '" + type + "'");
        return List.of();
    }

    private static List<String> prefixEach(String id, List<String> values) {
        return values.stream().map(value -> id + ":" + value).toList();
    }

    private List<String> mapRequirements(ConfigurationNode primary, ConfigurationNode fallback, List<String> warnings) {
        List<String> conditions = new ArrayList<>();
        for (ConfigurationNode req : requirementNodes(primary, fallback)) {
            String token = mapRequirement(req, warnings);
            if (token != null) {
                conditions.add(token);
            }
        }
        return conditions;
    }

    private static List<? extends ConfigurationNode> requirementNodes(
            ConfigurationNode primary, ConfigurationNode fallback) {
        if (!primary.virtual() && primary.isList()) {
            return primary.childrenList();
        }
        return !fallback.virtual() && fallback.isList() ? fallback.childrenList() : List.of();
    }

    private @Nullable String mapRequirement(ConfigurationNode req, List<String> warnings) {
        String type = req.node("type").getString("").strip().toLowerCase(Locale.ROOT);
        return switch (type) {
            case "permission" -> permissionCondition(req);
            case "placeholder" -> placeholderCondition(req, warnings);
            case "javascript", "js" ->
                skip(warnings, "skipped a 'javascript' requirement; JavaScript conditions are not supported");
            default -> skip(warnings, "skipped unknown requirement type '" + type + "'");
        };
    }

    private String permissionCondition(ConfigurationNode req) {
        String permission = req.node("permission").getString("").strip();
        boolean inverted = permission.startsWith("!");
        String node = inverted ? permission.substring(1).strip() : permission;
        return (inverted ? "!perm:" : "perm:") + node;
    }

    private @Nullable String placeholderCondition(ConfigurationNode req, List<String> warnings) {
        String placeholder = req.node("placeholder")
                .getString(req.node("placeHolder").getString(""))
                .strip();
        String value = req.node("value").getString("").strip();
        String action = req.node("action").getString("").strip().toUpperCase(Locale.ROOT);
        return conditionFor(action, placeholder, value, warnings);
    }

    private @Nullable String conditionFor(String action, String placeholder, String value, List<String> warnings) {
        String operator = numericOperator(action);
        if (operator != null) {
            return "expr:" + placeholder + " " + operator + " " + value;
        }
        return switch (action) {
            case "EQUALS_STRING", "EQUALSIGNORECASE_STRING" -> "equals-ignorecase:" + placeholder + " " + value;
            case "DIFFERENT_STRING" -> "!equals-ignorecase:" + placeholder + " " + value;
            case "CONTAINS_STRING", "CONTAINS" -> "contains:" + placeholder + " " + value;
            case "BOOLEAN" -> "expr:" + placeholder + " == " + value;
            default -> skip(warnings, "skipped placeholder requirement with unknown action '" + action + "'");
        };
    }

    private static @Nullable String numericOperator(String action) {
        return switch (action) {
            case "SUPERIOR", ">" -> ">";
            case "SUPERIOR_OR_EQUAL", ">=" -> ">=";
            case "INFERIOR", "LOWER", "<" -> "<";
            case "INFERIOR_OR_EQUAL", "LOWER_OR_EQUAL", "<=" -> "<=";
            case "EQUALS", "EQUAL_TO", "==" -> "==";
            case "DIFFERENT", "!=" -> "!=";
            default -> null;
        };
    }

    private static @Nullable String skip(List<String> warnings, String warning) {
        warnings.add(warning);
        return null;
    }

    private static List<String> merge(List<String> first, List<String> second) {
        if (first.isEmpty()) {
            return second;
        }
        if (second.isEmpty()) {
            return first;
        }
        List<String> all = new ArrayList<>(first);
        all.addAll(second);
        return all;
    }

    private static List<String> firstList(ConfigurationNode primary, ConfigurationNode fallback) {
        List<String> values = stringList(primary);
        return values.isEmpty() ? stringList(fallback) : values;
    }

    private static void setIfPresent(ConfigurationNode source, CommentedConfigurationNode target, String value)
            throws SerializationException {
        if (!source.virtual() && !source.isNull()) {
            target.set(value);
        }
    }

    private static List<String> stringList(ConfigurationNode node) {
        if (node.virtual() || node.isNull()) {
            return List.of();
        }
        if (node.isList()) {
            try {
                List<String> values = node.getList(String.class);
                return values == null ? List.of() : List.copyOf(values);
            } catch (SerializationException malformed) {
                return List.of();
            }
        }
        String scalar = node.getString();
        return scalar == null ? List.of() : List.of(scalar);
    }

    private static ConfigurationNode parseYaml(String yaml) {
        try {
            return YamlConfigurationLoader.builder()
                    .source(() -> new BufferedReader(new StringReader(yaml)))
                    .build()
                    .load();
        } catch (ConfigurateException failure) {
            throw new IllegalArgumentException("could not parse zMenu YAML", failure);
        }
    }

    private static String render(CommentedConfigurationNode spec) {
        StringWriter writer = new StringWriter();
        HoconConfigurationLoader loader = HoconConfigurationLoader.builder()
                .sink(() -> new BufferedWriter(writer))
                .build();
        try {
            loader.save(spec);
        } catch (ConfigurateException failure) {
            throw new IllegalStateException("failed to render converted menu", failure);
        }
        return writer.toString();
    }

    public record ConversionResult(String hocon, List<String> warnings) {
        public ConversionResult {
            Objects.requireNonNull(hocon, "hocon");
            warnings = List.copyOf(Objects.requireNonNull(warnings, "warnings"));
        }
    }
}
