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

import com.google.common.base.Splitter;
import org.jspecify.annotations.Nullable;
import org.spongepowered.configurate.CommentedConfigurationNode;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.hocon.HoconConfigurationLoader;
import org.spongepowered.configurate.serialize.SerializationException;
import org.spongepowered.configurate.yaml.YamlConfigurationLoader;

public final class DeluxeMenusConverter {

    private static final int SLOTS_PER_ROW = 9;

    private static final int MAX_ROWS = 6;

    private static final int DEFAULT_ROWS = 6;

    private static final Pattern MODIFIER = Pattern.compile("<\\w+=[^>]*>");

    private static final List<Gesture> GESTURES = List.of(
            new Gesture("left_click_commands", "left_click_requirement", "left"),
            new Gesture("right_click_commands", "right_click_requirement", "right"),
            new Gesture("shift_left_click_commands", "shift_left_click_requirement", "shift_left"),
            new Gesture("shift_right_click_commands", "shift_right_click_requirement", "shift_right"),
            new Gesture("middle_click_commands", "middle_click_requirement", "middle"),
            new Gesture("click_commands", "click_requirement", "any"));

    private static final String LEGACY_COLOUR_WARNING =
            "menu uses legacy '&' colour codes; they still render, but consider moving them to MiniMessage";

    public ConversionResult convert(String deluxeMenusYaml) {
        Objects.requireNonNull(deluxeMenusYaml, "deluxeMenusYaml");
        ConfigurationNode source = parseYaml(deluxeMenusYaml);
        List<String> warnings = new ArrayList<>();
        HoconConfigurationLoader loader = HoconConfigurationLoader.builder().build();
        CommentedConfigurationNode spec = loader.createNode();
        buildSpec(source, spec, warnings);
        return new ConversionResult(render(spec), List.copyOf(warnings));
    }

    private void buildSpec(ConfigurationNode source, CommentedConfigurationNode spec, List<String> warnings) {
        try {
            spec.node("title").set(source.node("menu_title").getString(""));
            openCommandNote(source).ifPresent(note -> spec.node("title").comment(note));
            spec.node("rows").set(rows(source, warnings));
            openRequirement(source, spec, warnings);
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

    private java.util.Optional<String> openCommandNote(ConfigurationNode source) {
        ConfigurationNode open = source.node("open_command");
        if (open.virtual() || open.isNull()) {
            return java.util.Optional.empty();
        }
        String value = open.isList() ? String.join(", ", stringList(open)) : open.getString("");
        if (value.isBlank()) {
            return java.util.Optional.empty();
        }
        return java.util.Optional.of("open_command: " + value + ". Wire this via /menu open or an openers.conf entry");
    }

    private void openRequirement(ConfigurationNode source, CommentedConfigurationNode spec, List<String> warnings)
            throws SerializationException {
        ConfigurationNode open = source.node("open_requirement");
        if (open.virtual() || open.isNull()) {
            return;
        }
        RequirementBlock block = requirementBlock(open, warnings);
        if (!block.conditions().isEmpty()) {
            spec.node("open-requirement").set(block.conditions());
        }
        if (!block.deny().isEmpty()) {
            warnings.add("open_requirement deny_commands are not representable in open-requirement; dropped");
        }
    }

    private void buildItems(ConfigurationNode items, CommentedConfigurationNode out, List<String> warnings)
            throws SerializationException {
        for (Map.Entry<Object, ? extends ConfigurationNode> entry :
                items.childrenMap().entrySet()) {
            buildItem(entry.getValue(), out.node(String.valueOf(entry.getKey())), warnings);
        }
    }

    private void buildItem(ConfigurationNode item, CommentedConfigurationNode out, List<String> warnings)
            throws SerializationException {
        setIfPresent(
                item.node("material"),
                out.node("material"),
                mapMaterial(item.node("material").getString("")));
        setIfPresent(
                item.node("display_name"),
                out.node("name"),
                item.node("display_name").getString(""));
        writeSlots(item, out);
        writeLore(item, out, warnings);
        if (!item.node("amount").virtual()) {
            out.node("decor", "amount").set(item.node("amount").getInt(1));
        }
        if (!item.node("priority").virtual()) {
            out.node("priority").set(item.node("priority").getInt(0));
        }
        buildView(item.node("view_requirement"), out, warnings);
        buildClick(item, out, warnings);
    }

    private void writeSlots(ConfigurationNode item, CommentedConfigurationNode out) throws SerializationException {
        ConfigurationNode slots = item.node("slots");
        if (!slots.virtual() && !slots.isNull()) {
            List<String> tokens = slots.isList() ? stringList(slots) : splitRange(slots.getString(""));
            out.node("slots").set(tokens);
            return;
        }
        ConfigurationNode slot = item.node("slot");
        if (!slot.virtual() && !slot.isNull()) {
            out.node("slot").set(slot.getInt(0));
        }
    }

    private static List<String> splitRange(String scalar) {
        List<String> tokens = new ArrayList<>();
        for (String part : Splitter.on(',').trimResults().omitEmptyStrings().split(scalar)) {
            tokens.add(part);
        }
        return tokens;
    }

    private void writeLore(ConfigurationNode item, CommentedConfigurationNode out, List<String> warnings)
            throws SerializationException {
        List<String> lore = stringList(item.node("lore"));
        if (!lore.isEmpty()) {
            out.node("lore").set(lore);
        }
        boolean legacy = lore.stream().anyMatch(line -> line.contains("&"))
                || item.node("display_name").getString("").contains("&");
        if (legacy && !warnings.contains(LEGACY_COLOUR_WARNING)) {
            warnings.add(LEGACY_COLOUR_WARNING);
        }
    }

    private void buildView(ConfigurationNode viewReq, CommentedConfigurationNode out, List<String> warnings)
            throws SerializationException {
        if (viewReq.virtual() || viewReq.isNull()) {
            return;
        }
        RequirementBlock block = requirementBlock(viewReq, warnings);
        if (block.conditions().isEmpty()) {
            return;
        }
        CommentedConfigurationNode view = out.node("view");
        view.node("requirements").set(block.conditions());
        if (block.minimum() > 0) {
            view.node("minimum").set(block.minimum());
        }
        if (!block.deny().isEmpty()) {
            warnings.add("view_requirement deny_commands are not representable in a view gate; dropped");
        }
    }

    private void buildClick(ConfigurationNode item, CommentedConfigurationNode out, List<String> warnings)
            throws SerializationException {
        for (Gesture gesture : GESTURES) {
            ConfigurationNode commands = item.node(gesture.commandsKey());
            ConfigurationNode requirement = item.node(gesture.requirementKey());
            boolean hasCommands = !commands.virtual() && !commands.isNull();
            boolean hasRequirement = !requirement.virtual() && !requirement.isNull();
            if (!hasCommands && !hasRequirement) {
                continue;
            }
            List<String> actions = hasCommands ? mapActions(commands, warnings) : List.of();
            RequirementBlock block = hasRequirement ? requirementBlock(requirement, warnings) : RequirementBlock.EMPTY;
            writeGesture(out.node("click", gesture.hoconKey()), actions, block);
        }
    }

    private void writeGesture(CommentedConfigurationNode node, List<String> actions, RequirementBlock block)
            throws SerializationException {
        if (block.isEmpty()) {
            node.set(actions);
            return;
        }
        node.node("actions").set(actions);
        if (!block.conditions().isEmpty()) {
            node.node("requirements").set(block.conditions());
        }
        if (!block.deny().isEmpty()) {
            node.node("deny").set(block.deny());
        }
        if (block.minimum() > 0) {
            node.node("minimum").set(block.minimum());
        }
        if (block.stopAtSuccess()) {
            node.node("stop_at_success").set(true);
        }
    }

    private RequirementBlock requirementBlock(ConfigurationNode block, List<String> warnings) {
        List<String> conditions = new ArrayList<>();
        for (ConfigurationNode requirement :
                block.node("requirements").childrenMap().values()) {
            String token = mapRequirement(requirement, warnings);
            if (token != null) {
                conditions.add(token);
            }
        }
        return new RequirementBlock(
                conditions,
                mapActions(block.node("deny_commands"), warnings),
                block.node("minimum_requirements").getInt(0),
                block.node("stop_at_success").getBoolean(false));
    }

    private @Nullable String mapRequirement(ConfigurationNode req, List<String> warnings) {
        String type = req.node("type").getString("").strip();
        boolean inverted = type.startsWith("!");
        String base = (inverted ? type.substring(1) : type).strip().toLowerCase(Locale.ROOT);
        if (base.equals("javascript")) {
            warnings.add("skipped a 'javascript' requirement; JavaScript conditions are not supported");
            return null;
        }
        String token = requirementToken(base, req, warnings);
        if (token == null) {
            warnings.add("skipped unknown requirement type '" + type + "'");
            return null;
        }
        return inverted ? "!" + token : token;
    }

    private @Nullable String requirementToken(String base, ConfigurationNode req, List<String> warnings) {
        return switch (base) {
            case "has permission" -> "perm:" + req.node("permission").getString("");
            case "has money" -> "has-money:" + req.node("amount").getString("0");
            case "has exp" -> "has-exp:" + req.node("amount").getString("0");
            case "has item" -> hasItem(req);
            case "string contains" -> "contains:" + operands(req);
            case "string equals ignorecase" -> "equals-ignorecase:" + operands(req);
            case "string equals" -> stringEquals(req, warnings);
            case "regex matches" ->
                "regex:" + req.node("input").getString("") + " "
                        + req.node("regex").getString("");
            case ">", ">=", "==", "<=", "<" ->
                "expr:" + req.node("input").getString("") + " " + base + " "
                        + req.node("output").getString("");
            default -> null;
        };
    }

    private static String hasItem(ConfigurationNode req) {
        String material = req.node("material").getString("");
        String amount = req.node("amount").getString("");
        return amount.isBlank() ? "has-item:" + material : "has-item:" + material + " " + amount;
    }

    private static String stringEquals(ConfigurationNode req, List<String> warnings) {
        warnings.add("mapped 'string equals' to a case-insensitive comparison; no exact-case condition exists");
        return "equals-ignorecase:" + operands(req);
    }

    private static String operands(ConfigurationNode req) {
        return req.node("input").getString("") + " " + req.node("output").getString("");
    }

    private List<String> mapActions(ConfigurationNode node, List<String> warnings) {
        List<String> refs = new ArrayList<>();
        for (String raw : stringList(node)) {
            String ref = mapAction(raw, warnings);
            if (ref != null) {
                refs.add(ref);
            }
        }
        return refs;
    }

    private @Nullable String mapAction(String rawCommand, List<String> warnings) {
        String command = stripModifiers(rawCommand, warnings).strip();
        if (command.isEmpty()) {
            return null;
        }
        if (!command.startsWith("[")) {
            return "command:" + command;
        }
        int end = command.indexOf(']');
        if (end < 0) {
            return "command:" + command;
        }
        String tag = command.substring(1, end).strip().toLowerCase(Locale.ROOT);
        String arg = command.substring(end + 1).strip();
        return mapTag(tag, arg, warnings);
    }

    private @Nullable String mapTag(String tag, String arg, List<String> warnings) {
        return switch (tag) {
            case "message" -> "message:" + arg;
            case "broadcast" -> "broadcast:" + arg;
            case "console" -> "console:" + arg;
            case "player" -> "command:" + arg;
            case "commandevent" -> "commandevent:" + arg;
            case "openguimenu" -> "open:" + arg;
            case "close", "closeinventory" -> "close";
            case "refresh" -> "refresh";
            case "sound" -> "sound:" + arg;
            case "broadcastsound" -> "broadcast-sound:" + arg;
            case "connect", "connectserver", "server" -> "connect:" + arg;
            case "chat", "chatplayer" -> "chat:" + arg;
            case "givemoney" -> "give-points:" + arg;
            case "takemoney" -> "take-points:" + arg;
            case "title" -> "title:" + arg;
            case "actionbar" -> "action-bar:" + arg;
            default -> {
                warnings.add("unknown click tag '[" + tag + "]' converted to a console command; verify it");
                yield "console:" + arg;
            }
        };
    }

    private String stripModifiers(String raw, List<String> warnings) {
        if (!MODIFIER.matcher(raw).find()) {
            return raw;
        }
        String stripped = MODIFIER.matcher(raw).replaceAll("");
        String note = "dropped a '<…=…>' command modifier during conversion";
        if (!warnings.contains(note)) {
            warnings.add(note);
        }
        return stripped;
    }

    private static String mapMaterial(String material) {
        String lower = material.toLowerCase(Locale.ROOT);
        if (lower.startsWith("head-")) {
            return "head:" + material.substring("head-".length());
        }
        if (lower.startsWith("basehead-")) {
            return "basehead:" + material.substring("basehead-".length());
        }
        if (lower.startsWith("hdb-")) {
            return "hdb:" + material.substring("hdb-".length());
        }
        return material;
    }

    private static void setIfPresent(ConfigurationNode source, CommentedConfigurationNode target, String value)
            throws SerializationException {
        if (!source.virtual() && !source.isNull()) {
            target.set(value);
        }
    }

    private static ConfigurationNode parseYaml(String yaml) {
        try {
            return YamlConfigurationLoader.builder()
                    .source(() -> new BufferedReader(new StringReader(yaml)))
                    .build()
                    .load();
        } catch (ConfigurateException failure) {
            throw new IllegalArgumentException("could not parse DeluxeMenus YAML", failure);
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

    private record Gesture(String commandsKey, String requirementKey, String hoconKey) {}

    private record RequirementBlock(List<String> conditions, List<String> deny, int minimum, boolean stopAtSuccess) {

        private static final RequirementBlock EMPTY = new RequirementBlock(List.of(), List.of(), 0, false);

        private boolean isEmpty() {
            return conditions.isEmpty() && deny.isEmpty() && minimum == 0 && !stopAtSuccess;
        }
    }

    public record ConversionResult(String hocon, List<String> warnings) {
        public ConversionResult {
            Objects.requireNonNull(hocon, "hocon");
            warnings = List.copyOf(Objects.requireNonNull(warnings, "warnings"));
        }
    }
}
