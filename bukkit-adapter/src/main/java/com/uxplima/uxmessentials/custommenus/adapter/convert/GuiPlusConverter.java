package com.uxplima.uxmessentials.custommenus.adapter.convert;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

import com.google.common.base.Splitter;
import org.jspecify.annotations.Nullable;
import org.spongepowered.configurate.CommentedConfigurationNode;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.hocon.HoconConfigurationLoader;
import org.spongepowered.configurate.serialize.SerializationException;
import org.spongepowered.configurate.yaml.YamlConfigurationLoader;

public final class GuiPlusConverter {

    private static final int MAX_ROWS = 6;

    private static final int DEFAULT_ROWS = 6;

    private static final Pattern HEX_COLOUR = Pattern.compile("#[0-9a-fA-F]{6}");

    private static final Pattern LONE_EQUALS = Pattern.compile("(?<![=<>!])=(?!=)");

    private static final String LEGACY_COLOUR_WARNING =
            "menu uses legacy '&', '§' or '#rrggbb' colour codes; they still render, but consider moving them to MiniMessage";

    private static final String INPUT_PLACEHOLDER_WARNING =
            "menu uses the %input% placeholder, which the engine has no equivalent for; it was left verbatim";

    private static final String ENCHANT_WARNING =
            "item enchantments were converted verbatim; verify the enchant names resolve on your Minecraft version";

    private static final String DELAY_WARNING =
            "a click-event executionDelay was dropped; the converted action runs without the delay";

    private static final String COOLDOWN_DURATION_WARNING =
            "a cooldown condition's duration was dropped; the cooldown length comes from the uxmessentials.cooldown "
                    + "quota nodes, not the menu";

    public ConversionResult convert(String guiPlusYaml) {
        Objects.requireNonNull(guiPlusYaml, "guiPlusYaml");
        ConfigurationNode source = parseYaml(guiPlusYaml);
        List<String> warnings = new ArrayList<>();
        HoconConfigurationLoader loader = HoconConfigurationLoader.builder().build();
        CommentedConfigurationNode spec = loader.createNode();
        buildSpec(source, spec, warnings);
        return new ConversionResult(render(spec), List.copyOf(warnings));
    }

    private void buildSpec(ConfigurationNode source, CommentedConfigurationNode spec, List<String> warnings) {
        try {
            String title = source.node("title").getString("");
            spec.node("title").set(title);
            warnLegacyOnce(title, List.of(), warnings);
            openCommandNote(source).ifPresent(note -> spec.node("title").comment(note));
            writeInventoryType(source, spec, warnings);
            spec.node("rows").set(rows(source, warnings));
            writeOpenRequirement(source, spec);
            buildItems(firstScene(source, warnings).node("items"), spec.node("items"), warnings);
        } catch (SerializationException failure) {
            throw new IllegalStateException("failed to build converted menu spec", failure);
        }
    }

    private Optional<String> openCommandNote(ConfigurationNode source) {
        String alias = source.node("commandAlias").getString("").strip();
        if (alias.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of("open command: /" + alias + ". Wire this via /menu open or an openers.conf entry");
    }

    private void writeInventoryType(ConfigurationNode source, CommentedConfigurationNode spec, List<String> warnings)
            throws SerializationException {
        String type = source.node("type").getString("chest").strip().toLowerCase(Locale.ROOT);
        switch (type) {
            case "", "chest" -> {}
            case "hopper", "dropper", "dispenser" -> spec.node("inventory-type").set(type);
            default -> warnings.add("inventory type '" + type + "' is not modelled; converted as a chest menu");
        }
    }

    private int rows(ConfigurationNode source, List<String> warnings) {
        ConfigurationNode rows = source.node("rows");
        if (rows.virtual() || rows.isNull()) {
            return DEFAULT_ROWS;
        }
        int declared = rows.getInt(DEFAULT_ROWS);
        if (declared > MAX_ROWS) {
            warnings.add("rows " + declared + " exceeds a chest maximum; clamped to " + MAX_ROWS);
        }
        return Math.max(1, Math.min(MAX_ROWS, declared));
    }

    private void writeOpenRequirement(ConfigurationNode source, CommentedConfigurationNode spec)
            throws SerializationException {
        String permission = source.node("permission").getString("").strip();
        if (!permission.isEmpty()) {
            spec.node("open-requirement").set(List.of("perm:" + permission));
        }
    }

    private ConfigurationNode firstScene(ConfigurationNode source, List<String> warnings) {
        ConfigurationNode scenes = source.node("scenes");
        Map<Object, ? extends ConfigurationNode> byId = scenes.childrenMap();
        if (byId.isEmpty()) {
            return scenes;
        }
        if (byId.size() > 1) {
            String id = source.node("id").getString(source.node("title").getString("this menu"));
            warnings.add("menu '" + id + "' has " + byId.size() + " scenes; only the first was converted");
        }
        ConfigurationNode zero = scenes.node("0");
        return !zero.virtual() && !zero.isNull()
                ? zero
                : byId.values().iterator().next();
    }

    private void buildItems(ConfigurationNode items, CommentedConfigurationNode out, List<String> warnings)
            throws SerializationException {
        for (Map.Entry<Object, ? extends ConfigurationNode> entry :
                items.childrenMap().entrySet()) {
            String id = String.valueOf(entry.getKey());
            buildItem(id, entry.getValue(), out.node(id), warnings);
        }
    }

    private void buildItem(String id, ConfigurationNode item, CommentedConfigurationNode out, List<String> warnings)
            throws SerializationException {
        setIfPresent(item.node("item"), out.node("material"));
        setIfPresent(item.node("item-name"), out.node("name"));
        List<String> lore = stringList(item.node("item-lore"));
        if (!lore.isEmpty()) {
            out.node("lore").set(lore);
        }
        warnLegacyOnce(item.node("item-name").getString(""), lore, warnings);
        writeSlot(id, item, out, warnings);
        buildDecor(item, out, warnings);
        buildClicks(item, out, warnings);
        buildView(item, out, warnings);
    }

    private void writeSlot(String id, ConfigurationNode item, CommentedConfigurationNode out, List<String> warnings)
            throws SerializationException {
        ConfigurationNode slot = item.node("slot");
        if (slot.virtual() || slot.isNull()) {
            warnings.add("item '" + id + "' has no slot; position it manually");
            return;
        }
        out.node("slots").set(List.of(String.valueOf(slot.getInt(0))));
    }

    private void buildDecor(ConfigurationNode item, CommentedConfigurationNode out, List<String> warnings)
            throws SerializationException {
        if (!item.node("amount").virtual()) {
            out.node("decor", "amount").set(item.node("amount").getInt(1));
        }
        if (item.node("unbreakable").getBoolean(false)) {
            out.node("decor", "unbreakable").set(true);
        }
        List<String> flags = stringList(item.node("item-flags"));
        if (!flags.isEmpty()) {
            out.node("decor", "flags").set(flags);
        }
        List<String> enchants = enchantList(item.node("item-enchants"));
        if (!enchants.isEmpty()) {
            out.node("decor", "enchantments").set(enchants);
            warnOnce(ENCHANT_WARNING, warnings);
        }
        if (isPresent(item.node("item-attributes"))) {
            warnings.add("item-attributes have no engine equivalent and were dropped");
        }
    }

    private static List<String> enchantList(ConfigurationNode node) {
        if (node.virtual() || node.isNull()) {
            return List.of();
        }
        List<String> out = new ArrayList<>();
        for (Map.Entry<Object, ? extends ConfigurationNode> entry :
                node.childrenMap().entrySet()) {
            out.add(entry.getKey() + ":" + entry.getValue().getInt(1));
        }
        return out;
    }

    private void buildClicks(ConfigurationNode item, CommentedConfigurationNode out, List<String> warnings)
            throws SerializationException {
        ConfigurationNode events = item.node("click-events");
        if (events.virtual() || events.isNull()) {
            return;
        }
        Map<String, List<String>> byGesture = new LinkedHashMap<>();
        for (Map.Entry<Object, ? extends ConfigurationNode> entry :
                events.childrenMap().entrySet()) {
            ConfigurationNode node = entry.getValue();
            warnDelay(node, warnings);
            List<String> refs = mapClickEvent(String.valueOf(entry.getKey()), node, warnings);
            if (!refs.isEmpty()) {
                byGesture
                        .computeIfAbsent(gestureOf(node, warnings), key -> new ArrayList<>())
                        .addAll(refs);
            }
        }
        for (Map.Entry<String, List<String>> gesture : byGesture.entrySet()) {
            out.node("click", gesture.getKey(), "actions").set(gesture.getValue());
        }
    }

    private void warnDelay(ConfigurationNode node, List<String> warnings) {
        if (node.node("executionDelay").getInt(0) > 0) {
            warnOnce(DELAY_WARNING, warnings);
        }
    }

    private String gestureOf(ConfigurationNode node, List<String> warnings) {
        String click = node.node("clickType").getString("").strip().toUpperCase(Locale.ROOT);
        return switch (click) {
            case "", "NONE" -> "any";
            case "LEFT" -> "left";
            case "RIGHT" -> "right";
            case "MIDDLE" -> "middle";
            case "SHIFT_LEFT" -> "shift_left";
            case "SHIFT_RIGHT" -> "shift_right";
            default -> unknownClick(click, warnings);
        };
    }

    private static String unknownClick(String click, List<String> warnings) {
        warnings.add("unknown clickType '" + click + "'; its action was placed on the any gesture");
        return "any";
    }

    private List<String> mapClickEvent(String rawType, ConfigurationNode node, List<String> warnings) {
        return switch (rawType.strip().toLowerCase(Locale.ROOT)) {
            case "message" -> valued("message", node.node("message"), warnings);
            case "command" -> commandRefs("command", node, warnings);
            case "console_command" -> commandRefs("console", node, warnings);
            case "title-click-event" -> titleRef(node, warnings);
            case "close-inventory" -> List.of("close");
            case "back" -> List.of("back");
            case "money-give" -> valued("give-points", node.node("amount"), warnings);
            case "money-remove" -> valued("take-points", node.node("amount"), warnings);
            case "player-points-remove" -> pointsRemove(node, warnings);
            case "sound-click-event" -> soundRef(node);
            case "teleport" -> teleportRef(node, warnings);
            case "server-click-event" -> valued("connect", node.node("server"), warnings);
            case "money-set" -> skip("money-set has no engine equivalent (there is no set-money action)", warnings);
            case "save-player-info" ->
                skip("save-player-info uses a math save-format with no engine equivalent", warnings);
            default -> skip("click-event '" + rawType + "' has no engine equivalent", warnings);
        };
    }

    private List<String> valued(String id, ConfigurationNode node, List<String> warnings) {
        String value = passthrough(node.getString(""), warnings).strip();
        return value.isEmpty() ? List.of() : List.of(id + ":" + value);
    }

    private List<String> commandRefs(String id, ConfigurationNode node, List<String> warnings) {
        if (node.node("setOp").getBoolean(false)) {
            warnings.add("a command event set setOp; the converted command runs as the player, not elevated");
        }
        List<String> refs = new ArrayList<>();
        for (String command : stringList(node.node("commands"))) {
            refs.add(id + ":" + passthrough(command, warnings));
        }
        return refs;
    }

    private List<String> pointsRemove(ConfigurationNode node, List<String> warnings) {
        List<String> refs = valued("take-points", node.node("amount"), warnings);
        if (!refs.isEmpty()) {
            warnings.add("player-points-remove was mapped to take-points (the PlayerPoints withdraw action)");
        }
        return refs;
    }

    private List<String> titleRef(ConfigurationNode node, List<String> warnings) {
        Map<String, String> parts = titleParts(node.node("title-format").getString(""));
        String title = passthrough(parts.getOrDefault("title", ""), warnings).strip();
        if (title.isEmpty()) {
            return skip("title-click-event has no title text", warnings);
        }
        String subtitle =
                passthrough(parts.getOrDefault("subtitle", ""), warnings).strip();
        Integer fadeIn = intOrNull(parts.get("fadein"));
        Integer stay = intOrNull(parts.get("stay"));
        Integer fadeOut = intOrNull(parts.get("fadeout"));
        if (fadeIn != null && stay != null && fadeOut != null) {
            return List.of("title:" + title + "|" + subtitle + "|" + fadeIn + "|" + stay + "|" + fadeOut);
        }
        return List.of(subtitle.isEmpty() ? "title:" + title : "title:" + title + "|" + subtitle);
    }

    private static Map<String, String> titleParts(String format) {
        Map<String, String> parts = new LinkedHashMap<>();
        List<String> tokens = Splitter.on('/').splitToList(format);
        for (int i = 0; i + 1 < tokens.size(); i++) {
            String key = tokens.get(i).strip().toLowerCase(Locale.ROOT);
            if (TITLE_KEYS.contains(key)) {
                parts.putIfAbsent(key, tokens.get(i + 1));
            }
        }
        return parts;
    }

    private static final List<String> TITLE_KEYS = List.of("title", "subtitle", "fadein", "stay", "fadeout");

    private List<String> teleportRef(ConfigurationNode node, List<String> warnings) {
        String location = node.node("location").getString("").strip();
        if (location.equalsIgnoreCase("current")) {
            return skip("teleport to 'current' has no fixed coordinates and was not converted", warnings);
        }
        List<String> parts = Splitter.on(',').trimResults().omitEmptyStrings().splitToList(location);
        if (parts.size() < 4) {
            return skip("teleport location '" + location + "' has no world and coordinates; skipped", warnings);
        }
        return List.of("teleport:" + String.join(" ", parts));
    }

    private static List<String> soundRef(ConfigurationNode node) {
        String sound = node.node("sound").getString("").strip();
        if (sound.isEmpty()) {
            return List.of();
        }
        String volume = node.node("volume").getString("1").strip();
        String pitch = node.node("pitch").getString("1").strip();
        return List.of("sound:" + sound + " " + volume + " " + pitch);
    }

    private void buildView(ConfigurationNode item, CommentedConfigurationNode out, List<String> warnings)
            throws SerializationException {
        List<String> requirements = new ArrayList<>();
        for (Map.Entry<Object, ? extends ConfigurationNode> entry :
                item.node("conditions").childrenMap().entrySet()) {
            ConfigurationNode node = entry.getValue();
            mapConditionToken(String.valueOf(entry.getKey()), node, warnings)
                    .ifPresent(
                            token -> requirements.add(node.node("inverted").getBoolean(false) ? "!" + token : token));
        }
        List<String> deny = denyMessage(item, warnings);
        if (requirements.isEmpty() && deny.isEmpty()) {
            return;
        }
        if (!requirements.isEmpty()) {
            out.node("view", "requirements").set(requirements);
        }
        if (!deny.isEmpty()) {
            out.node("view", "deny").set(deny);
        }
    }

    private Optional<String> mapConditionToken(String rawType, ConfigurationNode node, List<String> warnings) {
        return switch (rawType.strip().toLowerCase(Locale.ROOT)) {
            case "has-money" -> valuedToken("has-money", node.node("required-balance"));
            case "has-permission" -> valuedToken("perm", node.node("permission"));
            case "has-empty-slots" -> valuedToken("has-empty-slots", node.node("free-slots"));
            case "level-required" -> valuedToken("has-level", node.node("level"));
            case "xp-required" -> valuedToken("has-exp", node.node("xp"));
            case "player-points" -> valuedToken("has-points", node.node("amount"));
            case "conditional-placeholder" -> exprToken(node, warnings);
            case "cooldown" -> cooldownToken(node, warnings);
            default -> skipCondition(rawType, warnings);
        };
    }

    private static Optional<String> valuedToken(String id, ConfigurationNode node) {
        String value = node.getString("").strip();
        return value.isEmpty() ? Optional.empty() : Optional.of(id + ":" + value);
    }

    private Optional<String> exprToken(ConfigurationNode node, List<String> warnings) {
        String raw = node.node("conditional_condition").getString("").strip();
        if (raw.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of("expr:" + translateOperators(passthrough(raw, warnings)));
    }

    private static String translateOperators(String condition) {
        String rewritten = condition.replace("(!=)", "!=").replace("(=)", "==");
        return LONE_EQUALS.matcher(rewritten).replaceAll("==");
    }

    private Optional<String> cooldownToken(ConfigurationNode node, List<String> warnings) {
        String id = node.node("id").getString("").strip();
        if (id.isEmpty()) {
            return Optional.empty();
        }
        warnOnce(COOLDOWN_DURATION_WARNING, warnings);
        return Optional.of("cooldown:" + id);
    }

    private List<String> denyMessage(ConfigurationNode item, List<String> warnings) {
        String message = item.node("conditionFailMessage").getString("");
        if (message.isBlank()) {
            return List.of();
        }
        return List.of("message:" + passthrough(message, warnings));
    }

    private static Optional<String> skipCondition(String type, List<String> warnings) {
        warnings.add("condition '" + type + "' has no engine equivalent and was dropped");
        return Optional.empty();
    }

    private static List<String> skip(String warning, List<String> warnings) {
        warnings.add(warning);
        return List.of();
    }

    private String passthrough(String text, List<String> warnings) {
        if (text.contains("%input%")) {
            warnOnce(INPUT_PLACEHOLDER_WARNING, warnings);
        }
        return text;
    }

    private static @Nullable Integer intOrNull(@Nullable String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        try {
            return Integer.valueOf(token.strip());
        } catch (NumberFormatException notANumber) {
            return null;
        }
    }

    private static void warnOnce(String warning, List<String> warnings) {
        if (!warnings.contains(warning)) {
            warnings.add(warning);
        }
    }

    private void warnLegacyOnce(String text, List<String> lore, List<String> warnings) {
        boolean legacy = hasLegacy(text) || lore.stream().anyMatch(GuiPlusConverter::hasLegacy);
        if (legacy) {
            warnOnce(LEGACY_COLOUR_WARNING, warnings);
        }
    }

    private static boolean hasLegacy(String line) {
        return line.contains("&")
                || line.contains("§")
                || HEX_COLOUR.matcher(line).find();
    }

    private static boolean isPresent(ConfigurationNode node) {
        return !node.virtual() && !node.isNull();
    }

    private static void setIfPresent(ConfigurationNode source, CommentedConfigurationNode target)
            throws SerializationException {
        if (isPresent(source)) {
            target.set(source.getString(""));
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
            throw new IllegalArgumentException("could not parse GUIPlus YAML", failure);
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
