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
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import com.google.common.base.Splitter;
import org.jspecify.annotations.Nullable;
import org.spongepowered.configurate.CommentedConfigurationNode;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.hocon.HoconConfigurationLoader;
import org.spongepowered.configurate.serialize.SerializationException;
import org.spongepowered.configurate.yaml.YamlConfigurationLoader;

public final class OguiConverter {

    private static final int SLOTS_PER_ROW = 9;

    private static final int MAX_ROWS = 6;

    private static final int DEFAULT_ROWS = 6;

    private static final Pattern HEX_COLOUR = Pattern.compile("#[0-9a-fA-F]{6}");

    private static final Pattern SLOT_KEY = Pattern.compile("\\d+");

    private static final Splitter SLOT_COMMAS = Splitter.on(',').trimResults().omitEmptyStrings();

    private static final String LEGACY_COLOUR_WARNING =
            "menu uses legacy '&' or '#rrggbb' colour codes; they still render, but consider moving them to MiniMessage";

    public ConversionResult convert(String oguiYaml) {
        Objects.requireNonNull(oguiYaml, "oguiYaml");
        ConfigurationNode source = parseYaml(oguiYaml);
        List<String> warnings = new ArrayList<>();
        HoconConfigurationLoader loader = HoconConfigurationLoader.builder().build();
        CommentedConfigurationNode spec = loader.createNode();
        buildSpec(source, spec, warnings);
        return new ConversionResult(render(spec), List.copyOf(warnings));
    }

    private void buildSpec(ConfigurationNode source, CommentedConfigurationNode spec, List<String> warnings) {
        ConfigurationNode gui = firstGui(source, warnings);
        try {
            spec.node("title").set(gui.node("title").getString(""));
            openCommandNote(gui).ifPresent(note -> spec.node("title").comment(note));
            warnNonChest(gui, warnings);
            spec.node("rows").set(rows(gui, warnings));
            buildItems(gui, gui.node("items"), spec.node("items"), warnings);
        } catch (SerializationException failure) {
            throw new IllegalStateException("failed to build converted menu spec", failure);
        }
    }

    private ConfigurationNode firstGui(ConfigurationNode source, List<String> warnings) {
        if (!source.node("items").virtual() || !source.node("title").virtual()) {
            return source;
        }
        Map<Object, ? extends ConfigurationNode> roots = source.childrenMap();
        if (roots.isEmpty()) {
            return source;
        }
        Map.Entry<Object, ? extends ConfigurationNode> first =
                roots.entrySet().iterator().next();
        if (roots.size() > 1) {
            warnings.add("file declares " + roots.size() + " GUIs; only the first, '" + first.getKey()
                    + "', was converted. Split the others into their own files");
        }
        return first.getValue();
    }

    private Optional<String> openCommandNote(ConfigurationNode gui) {
        ConfigurationNode commands = gui.node("commands");
        if (commands.virtual() || commands.isNull()) {
            return Optional.empty();
        }
        String value = commands.isList() ? String.join(", ", stringList(commands)) : commands.getString("");
        if (value.isBlank()) {
            return Optional.empty();
        }
        return Optional.of("open commands: " + value + ". Wire this via /menu open or an openers.conf entry");
    }

    private void warnNonChest(ConfigurationNode gui, List<String> warnings) {
        String type = gui.node("inventory_type").getString("").strip();
        if (!type.isEmpty() && !type.equalsIgnoreCase("CHEST")) {
            warnings.add("inventory_type '" + type + "' is not a chest; converted as a chest menu, adjust the rows");
        }
    }

    private int rows(ConfigurationNode gui, List<String> warnings) {
        ConfigurationNode rows = gui.node("rows");
        if (!rows.virtual() && !rows.isNull()) {
            int declared = rows.getInt(DEFAULT_ROWS);
            if (declared > MAX_ROWS) {
                warnings.add("rows " + declared + " exceeds a chest maximum; clamped to " + MAX_ROWS);
            }
            return Math.max(1, Math.min(MAX_ROWS, declared));
        }
        ConfigurationNode size = gui.node("size");
        if (size.virtual() || size.isNull()) {
            return DEFAULT_ROWS;
        }
        int declared = size.getInt(DEFAULT_ROWS * SLOTS_PER_ROW);
        if (declared > MAX_ROWS * SLOTS_PER_ROW) {
            warnings.add("size " + declared + " exceeds a chest maximum; clamped to " + MAX_ROWS + " rows");
        }
        return Math.max(1, Math.min(MAX_ROWS, declared / SLOTS_PER_ROW));
    }

    private void buildItems(
            ConfigurationNode gui, ConfigurationNode items, CommentedConfigurationNode out, List<String> warnings)
            throws SerializationException {
        for (Map.Entry<Object, ? extends ConfigurationNode> entry :
                items.childrenMap().entrySet()) {
            String key = String.valueOf(entry.getKey());
            buildItem(gui, key, entry.getValue(), out.node(key), warnings);
        }
    }

    private void buildItem(
            ConfigurationNode gui,
            String key,
            ConfigurationNode item,
            CommentedConfigurationNode out,
            List<String> warnings)
            throws SerializationException {
        writeMaterial(item, out, warnings);
        setIfPresent(item.node("name"), out.node("name"), item.node("name").getString(""));
        List<String> lore = stringList(item.node("lore"));
        if (!lore.isEmpty()) {
            out.node("lore").set(lore);
        }
        warnLegacyOnce(item.node("name").getString(""), lore, warnings);
        writeSlots(key, item, out, warnings);
        if (!item.node("amount").virtual()) {
            out.node("decor", "amount").set(item.node("amount").getInt(1));
        }
        if (!item.node("priority").virtual()) {
            out.node("priority").set(item.node("priority").getInt(0));
        }
        warnElseItem(key, item, warnings);
        buildClicks(gui, item, out, warnings);
        buildView(item, out, warnings);
    }

    private void writeMaterial(ConfigurationNode item, CommentedConfigurationNode out, List<String> warnings)
            throws SerializationException {
        String material = item.node("material").getString("").strip();
        String type = item.node("item_type").getString("vanilla").strip().toLowerCase(Locale.ROOT);
        String itemId = item.node("item_id").getString("").strip();
        String resolved = resolveMaterial(material, type, itemId, warnings);
        if (!resolved.isEmpty()) {
            out.node("material").set(resolved);
        }
    }

    private String resolveMaterial(String material, String type, String itemId, List<String> warnings) {
        if (type.equals("headdatabase") && !itemId.isEmpty()) {
            return "hdb:" + itemId;
        }
        if (!itemId.isEmpty() && !type.equals("vanilla")) {
            warnings.add("item uses a '" + type + "' custom item ('" + itemId
                    + "'); only its material was converted, set the provider icon manually");
        }
        return material;
    }

    private void writeSlots(String key, ConfigurationNode item, CommentedConfigurationNode out, List<String> warnings)
            throws SerializationException {
        ConfigurationNode slot = item.node("slot");
        if (!slot.virtual() && !slot.isNull()) {
            out.node("slots").set(slotTokens(slot));
            return;
        }
        ConfigurationNode slots = item.node("slots");
        if (!slots.virtual() && !slots.isNull()) {
            out.node("slots").set(slotTokens(slots));
            return;
        }
        if (SLOT_KEY.matcher(key).matches()) {
            out.node("slots").set(List.of(key));
            return;
        }
        warnings.add("item '" + key + "' has no slot/slots and its key is not a slot number; position it manually");
    }

    private static List<String> slotTokens(ConfigurationNode node) {
        List<String> tokens = new ArrayList<>();
        List<String> entries = node.isList() ? stringList(node) : List.of(node.getString(""));
        for (String entry : entries) {
            SLOT_COMMAS.split(entry).forEach(tokens::add);
        }
        return tokens;
    }

    private void buildClicks(
            ConfigurationNode gui, ConfigurationNode item, CommentedConfigurationNode out, List<String> warnings)
            throws SerializationException {
        List<String> any = anyActions(gui, item, warnings);
        if (!any.isEmpty()) {
            out.node("click", "any", "actions").set(any);
        }
        ConfigurationNode clickActions = item.node("click_actions");
        if (clickActions.virtual() || clickActions.isNull()) {
            return;
        }
        for (Map.Entry<Object, ? extends ConfigurationNode> entry :
                clickActions.childrenMap().entrySet()) {
            writeGestureActions(String.valueOf(entry.getKey()), entry.getValue(), out, warnings);
        }
    }

    private void writeGestureActions(
            String clickType, ConfigurationNode actions, CommentedConfigurationNode out, List<String> warnings)
            throws SerializationException {
        String gesture = gestureFor(clickType);
        if (gesture == null) {
            warnings.add("skipped unknown click type '" + clickType + "'");
            return;
        }
        List<String> refs = mapActions(actions, warnings);
        if (!refs.isEmpty()) {
            out.node("click", gesture, "actions").set(refs);
        }
    }

    private List<String> anyActions(ConfigurationNode gui, ConfigurationNode item, List<String> warnings) {
        List<String> refs = new ArrayList<>();
        for (String command : stringList(item.node("commands"))) {
            refs.add("console:" + subVars(command));
        }
        refs.addAll(mapActions(item.node("actions"), warnings));
        typeAction(gui, item, warnings).ifPresent(refs::add);
        if (item.node("close").getBoolean(false) && !refs.contains("close")) {
            refs.add("close");
        }
        return refs;
    }

    private Optional<String> typeAction(ConfigurationNode gui, ConfigurationNode item, List<String> warnings) {
        String type =
                item.node("type").getString("").strip().toUpperCase(Locale.ROOT).replace('-', '_');
        return switch (type) {
            case "", "NONE" -> Optional.empty();
            case "BACK" -> Optional.of("back");
            case "CLOSE", "CLOSE_INVENTORY" -> Optional.of("close");
            case "INVENTORY" -> openTarget(item.node("inventory").getString("").strip());
            case "MAIN_MENU" -> mainMenuAction(gui, warnings);
            default -> skipType(type, warnings);
        };
    }

    private Optional<String> mainMenuAction(ConfigurationNode gui, List<String> warnings) {
        String main = gui.node("main_menu").getString("").strip();
        if (main.isEmpty()) {
            warnings.add("a MAIN_MENU button has no gui-level main_menu; skipped its action");
            return Optional.empty();
        }
        return Optional.of("open:" + main);
    }

    private Optional<String> skipType(String type, List<String> warnings) {
        warnings.add("button type '" + type + "' is not converted; wire its action manually");
        return Optional.empty();
    }

    private List<String> mapActions(ConfigurationNode actions, List<String> warnings) {
        List<String> refs = new ArrayList<>();
        for (ConfigurationNode action : actions.childrenList()) {
            refs.addAll(mapAction(action, warnings));
        }
        return refs;
    }

    private List<String> mapAction(ConfigurationNode action, List<String> warnings) {
        String type = action.node("type")
                .getString("")
                .strip()
                .toUpperCase(Locale.ROOT)
                .replace('-', '_');
        return switch (type) {
            case "PLAYER_MESSAGE" -> valued("message", action.node("message"));
            case "BROADCAST" -> valued("broadcast", action.node("message"));
            case "ACTION_BAR" -> valued("action-bar", action.node("message"));
            case "TITLE" -> titleRef(action);
            case "SOUND" -> soundRef("sound", action);
            case "BROADCAST_SOUND" -> soundRef("broadcast-sound", action);
            case "TELEPORT" -> teleportRef(action);
            case "CONSOLE_COMMAND" -> valued("console", action.node("command"));
            case "PLAYER_COMMAND" -> valued("command", action.node("command"));
            case "RANDOM_CONSOLE_COMMAND" -> randomRef("console-random", action);
            case "RANDOM_PLAYER_COMMAND" -> randomRef("command-random", action);
            case "OPEN_INVENTORY" -> openList(action.node("inventory").getString(""));
            case "OPEN_GUI" -> openList(first(action, "gui", "inventory"));
            case "OPEN_BEDROCK_FORM", "OPEN_BEDROCK_DIALOGUE" -> openList(first(action, "inventory", "gui"));
            case "CLOSE_INVENTORY" -> List.of("close");
            case "BACK" -> List.of("back");
            case "SERVER_CONNECT" -> connectRef(action);
            case "SCRIPT" -> skipScript(warnings);
            default -> unknownAction(action, type, warnings);
        };
    }

    private static List<String> valued(String id, ConfigurationNode node) {
        String value = subVars(node.getString(""));
        return value.isEmpty() ? List.of() : List.of(id + ":" + value);
    }

    private static List<String> titleRef(ConfigurationNode action) {
        String title = subVars(action.node("title").getString(""));
        String subtitle = subVars(action.node("subtitle").getString(""));
        if (title.isEmpty() && subtitle.isEmpty()) {
            return List.of();
        }
        return List.of(subtitle.isEmpty() ? "title:" + title : "title:" + title + "|" + subtitle);
    }

    private static List<String> soundRef(String id, ConfigurationNode action) {
        String sound = action.node("sound").getString("").strip();
        return sound.isEmpty() ? List.of() : List.of(id + ":" + sound);
    }

    private static List<String> teleportRef(ConfigurationNode action) {
        String world = action.node("world").getString("world").strip();
        String coords = action.node("x").getString("0") + " "
                + action.node("y").getString("64") + " "
                + action.node("z").getString("0") + " "
                + action.node("yaw").getString("0") + " "
                + action.node("pitch").getString("0");
        return List.of("teleport:" + world + " " + coords);
    }

    private static List<String> randomRef(String id, ConfigurationNode action) {
        List<String> commands = stringList(action.node("commands"));
        if (commands.isEmpty()) {
            return List.of();
        }
        String joined = commands.stream().map(OguiConverter::subVars).collect(Collectors.joining(";"));
        return List.of(id + ":" + joined);
    }

    private static List<String> openList(String target) {
        return openTarget(target).map(List::of).orElse(List.of());
    }

    private static Optional<String> openTarget(String target) {
        String stripped = target.strip();
        return stripped.isEmpty() ? Optional.empty() : Optional.of("open:" + stripped);
    }

    private static List<String> connectRef(ConfigurationNode action) {
        String server = action.node("server").getString("").strip();
        return server.isEmpty() ? List.of() : List.of("connect:" + server);
    }

    private static List<String> skipScript(List<String> warnings) {
        warnings.add("skipped a SCRIPT action; JavaScript actions are not supported");
        return List.of();
    }

    private static List<String> unknownAction(ConfigurationNode action, String type, List<String> warnings) {
        String command = action.node("command").getString("").strip();
        if (!command.isEmpty()) {
            warnings.add("unknown action type '" + type + "' converted to a console command; verify it");
            return List.of("console:" + subVars(command));
        }
        warnings.add("skipped unknown action type '" + type + "'");
        return List.of();
    }

    private void buildView(ConfigurationNode item, CommentedConfigurationNode out, List<String> warnings)
            throws SerializationException {
        ViewGate gate = new ViewGate();
        foldConditions(item.node("conditions"), gate, warnings);
        foldConditions(item.node("view-requirements"), gate, warnings);
        gate.writeTo(out, warnings);
    }

    private void foldConditions(ConfigurationNode node, ViewGate gate, List<String> warnings) {
        if (node.virtual() || node.isNull()) {
            return;
        }
        for (ConfigurationNode condition : node.childrenList()) {
            mapCondition(condition, gate, warnings);
        }
    }

    private void mapCondition(ConfigurationNode condition, ViewGate gate, List<String> warnings) {
        String type = condition.node("type").getString("").strip().toUpperCase(Locale.ROOT);
        switch (type) {
            case "VAULT_MONEY", "MONEY" ->
                gate.add("has-money:" + condition.node("amount").getString("0"));
            case "XP_LEVEL", "LEVEL" ->
                gate.add("has-level:" + condition.node("amount").getString("0"));
            case "XP_POINTS", "XP" ->
                gate.add("has-exp:" + condition.node("amount").getString("0"));
            case "ITEM" -> gate.add(itemCondition(condition));
            case "PERMISSION" -> gate.add(permissionCondition(condition));
            case "WORLD" -> worldCondition(condition, gate, warnings);
            case "PLACEHOLDER" -> placeholderCondition(condition, gate, warnings);
            case "EXPRESSION" ->
                gate.add("expr:" + subVars(condition.node("expression").getString("")));
            case "PLACEHOLDER_EQUALS" -> gate.add("equals-ignorecase:" + operands(condition));
            case "PLACEHOLDER_CONTAINS" -> gate.add("contains:" + operands(condition));
            case "PLACEHOLDER_GREATER_THAN" -> gate.add("expr:" + placeholder(condition) + " > " + value(condition));
            case "PLACEHOLDER_LESS_THAN" -> gate.add("expr:" + placeholder(condition) + " < " + value(condition));
            case "SCRIPT" -> warnings.add("skipped a SCRIPT condition; JavaScript conditions are not supported");
            default -> warnings.add("skipped unsupported condition type '" + type + "'");
        }
    }

    private static String itemCondition(ConfigurationNode condition) {
        String material = condition.node("material").getString("").strip();
        String amount = condition.node("amount").getString("").strip();
        return amount.isEmpty() ? "has-item:" + material : "has-item:" + material + " " + amount;
    }

    private static String permissionCondition(ConfigurationNode condition) {
        String permission = condition.node("permission").getString("").strip();
        boolean inverted = permission.startsWith("!");
        String node = inverted ? permission.substring(1).strip() : permission;
        return (inverted ? "!perm:" : "perm:") + node;
    }

    private void worldCondition(ConfigurationNode condition, ViewGate gate, List<String> warnings) {
        List<String> worlds = worldNames(condition);
        if (worlds.isEmpty()) {
            warnings.add("skipped a WORLD condition that names no world");
            return;
        }
        if (condition.node("blacklist").getBoolean(false)) {
            worlds.forEach(world -> gate.add("!world:" + world));
        } else if (worlds.size() == 1) {
            gate.add("world:" + worlds.get(0));
        } else {
            gate.orMembership(worlds.stream().map(world -> "world:" + world).toList(), warnings);
        }
    }

    private static List<String> worldNames(ConfigurationNode condition) {
        List<String> worlds = stringList(condition.node("worlds"));
        if (!worlds.isEmpty()) {
            return new ArrayList<>(worlds);
        }
        String single = condition.node("world").getString("").strip();
        return single.isEmpty() ? new ArrayList<>() : new ArrayList<>(List.of(single));
    }

    private void placeholderCondition(ConfigurationNode condition, ViewGate gate, List<String> warnings) {
        String placeholder = placeholder(condition);
        String value = value(condition);
        String operator = condition.node("operator").getString("==").strip().toLowerCase(Locale.ROOT);
        String token = placeholderToken(operator, placeholder, value);
        if (token == null) {
            warnings.add("skipped a PLACEHOLDER condition with unknown operator '" + operator + "'");
            return;
        }
        gate.add(token);
    }

    private static @Nullable String placeholderToken(String operator, String placeholder, String value) {
        return switch (operator) {
            case "==", "=", "!=", ">", "<", ">=", "<=" ->
                "expr:" + placeholder + " " + (operator.equals("=") ? "==" : operator) + " " + value;
            case "equals" -> "equals-ignorecase:" + placeholder + " " + value;
            case "not_equals" -> "!equals-ignorecase:" + placeholder + " " + value;
            case "contains" -> "contains:" + placeholder + " " + value;
            default -> null;
        };
    }

    private static String operands(ConfigurationNode condition) {
        return placeholder(condition) + " " + value(condition);
    }

    private static String placeholder(ConfigurationNode condition) {
        return subVars(condition.node("placeholder").getString("").strip());
    }

    private static String value(ConfigurationNode condition) {
        return subVars(condition.node("value").getString("").strip());
    }

    private static String subVars(String text) {
        return text.replace("{player}", "%player%");
    }

    private static String first(ConfigurationNode node, String... keys) {
        for (String key : keys) {
            String value = node.node(key).getString("");
            if (!value.isEmpty()) {
                return value;
            }
        }
        return "";
    }

    private static @Nullable String gestureFor(String click) {
        return switch (click.strip().toUpperCase(Locale.ROOT)) {
            case "ANY", "ALL", "" -> "any";
            case "LEFT", "LEFT_CLICK" -> "left";
            case "RIGHT", "RIGHT_CLICK" -> "right";
            case "SHIFT_LEFT", "SHIFT_LEFT_CLICK" -> "shift_left";
            case "SHIFT_RIGHT", "SHIFT_RIGHT_CLICK" -> "shift_right";
            case "MIDDLE", "MIDDLE_CLICK" -> "middle";
            default -> null;
        };
    }

    private void warnLegacyOnce(String name, List<String> lore, List<String> warnings) {
        boolean legacy = hasLegacy(name) || lore.stream().anyMatch(OguiConverter::hasLegacy);
        if (legacy && !warnings.contains(LEGACY_COLOUR_WARNING)) {
            warnings.add(LEGACY_COLOUR_WARNING);
        }
    }

    private static boolean hasLegacy(String line) {
        return line.contains("&") || HEX_COLOUR.matcher(line).find();
    }

    private void warnElseItem(String key, ConfigurationNode item, List<String> warnings) {
        boolean present = isPresent(item.node("else_item")) || isPresent(item.node("else-item"));
        if (present) {
            warnings.add("item '" + key
                    + "' has an else_item fallback; our view gate hides the item instead. The fallback was dropped");
        }
    }

    private static boolean isPresent(ConfigurationNode node) {
        return !node.virtual() && !node.isNull();
    }

    private static void setIfPresent(ConfigurationNode source, CommentedConfigurationNode target, String value)
            throws SerializationException {
        if (isPresent(source)) {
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
            throw new IllegalArgumentException("could not parse OGUI YAML", failure);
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

    private static final class ViewGate {

        private final List<String> mandatory = new ArrayList<>();
        private final List<String> orGroup = new ArrayList<>();

        void add(String token) {
            mandatory.add(token);
        }

        void orMembership(List<String> tokens, List<String> warnings) {
            if (!orGroup.isEmpty()) {
                warnings.add("a second multi-world WORLD condition was dropped; only one OR-group is representable");
                return;
            }
            orGroup.addAll(tokens);
        }

        void writeTo(CommentedConfigurationNode out, List<String> warnings) throws SerializationException {
            if (mandatory.isEmpty() && orGroup.isEmpty()) {
                return;
            }
            CommentedConfigurationNode view = out.node("view");
            if (mandatory.isEmpty()) {
                view.node("requirements").set(orGroup);
                view.node("minimum").set(1);
                return;
            }
            List<String> all = new ArrayList<>(mandatory);
            if (!orGroup.isEmpty()) {
                warnings.add("combined a multi-world WORLD membership with other requirements; "
                        + "emitted them all as mandatory, verify");
                all.addAll(orGroup);
            }
            view.node("requirements").set(all);
        }
    }

    public record ConversionResult(String hocon, List<String> warnings) {
        public ConversionResult {
            Objects.requireNonNull(hocon, "hocon");
            warnings = List.copyOf(Objects.requireNonNull(warnings, "warnings"));
        }
    }
}
