package com.uxplima.uxmessentials.custommenus.adapter;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

import com.uxplima.uxmessentials.custommenus.adapter.inbound.command.OpenCommandSpec;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.ArgumentSpec;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.ArgumentSpec.ArgType;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.spec.MenuSpec;
import com.uxplima.uxmlib.menu.spec.MenuSpecException;
import com.uxplima.uxmlib.menu.spec.MenuSpecLoader;
import org.jspecify.annotations.Nullable;
import org.spongepowered.configurate.CommentedConfigurationNode;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.hocon.HoconConfigurationLoader;

public final class CustomMenuLoader {

    private static final String RESERVED_OPENERS_FILE = "openers.conf";

    private static final String RESERVED_PATTERNS_FILE = "patterns.conf";

    private static final String RESERVED_PLACEHOLDERS_FILE = "placeholders.conf";

    private final MenuSpecLoader specLoader;
    private final MenuBindings bindings;
    private final Menus menus;
    private final Logger log;
    private final CustomPlaceholders customPlaceholders;

    public CustomMenuLoader(
            MenuSpecLoader specLoader,
            MenuBindings bindings,
            Menus menus,
            Logger log,
            CustomPlaceholders customPlaceholders) {
        this.specLoader = Objects.requireNonNull(specLoader, "specLoader");
        this.bindings = Objects.requireNonNull(bindings, "bindings");
        this.menus = Objects.requireNonNull(menus, "menus");
        this.log = Objects.requireNonNull(log, "log");
        this.customPlaceholders = Objects.requireNonNull(customPlaceholders, "customPlaceholders");
    }

    public CustomMenuLoader(MenuSpecLoader specLoader, MenuBindings bindings, Menus menus, Logger log) {
        this(specLoader, bindings, menus, log, new CustomPlaceholders(bindings));
    }

    public record LoadResult(
            int loaded, List<String> loadedNames, List<String> skipped, Map<String, OpenCommandSpec> openCommands) {

        public LoadResult {
            loadedNames = List.copyOf(Objects.requireNonNull(loadedNames, "loadedNames"));
            skipped = List.copyOf(Objects.requireNonNull(skipped, "skipped"));
            openCommands = Map.copyOf(Objects.requireNonNull(openCommands, "openCommands"));
        }

        public LoadResult(List<String> loadedNames, List<String> skipped, Map<String, OpenCommandSpec> openCommands) {
            this(loadedNames.size(), loadedNames, skipped, openCommands);
        }

        public LoadResult(List<String> loadedNames, List<String> skipped) {
            this(loadedNames, skipped, Map.of());
        }
    }

    public LoadResult loadFrom(Path menusDir) {
        Objects.requireNonNull(menusDir, "menusDir");
        if (!Files.isDirectory(menusDir)) {
            customPlaceholders.reload(Map.of());
            return new LoadResult(List.of(), List.of());
        }
        ConfigurationNode globalPatterns = loadGlobalPatterns(menusDir);
        customPlaceholders.reload(loadGlobalPlaceholders(menusDir));
        List<String> loaded = new ArrayList<>();
        List<String> skipped = new ArrayList<>();
        Map<String, OpenCommandSpec> openCommands = new LinkedHashMap<>();
        try (Stream<Path> entries = Files.list(menusDir)) {
            for (Path file : confFiles(entries)) {
                loadOne(file, globalPatterns, loaded, skipped, openCommands);
            }
        } catch (java.io.IOException failure) {
            log.warn("could not list menu directory {} : {}", menusDir, String.valueOf(failure.getMessage()));
        }
        log.info("loaded {} custom menus, skipped {}", loaded.size(), skipped.size());
        return new LoadResult(loaded, skipped, openCommands);
    }

    public record SingleLoad(String name, boolean found, int loaded, int skipped) {
        public SingleLoad {
            Objects.requireNonNull(name, "name");
        }
    }

    public SingleLoad loadSingle(Path menusDir, String name) {
        Objects.requireNonNull(menusDir, "menusDir");
        Objects.requireNonNull(name, "name");
        Path file = menusDir.resolve(name + ".conf");
        if (!Files.isDirectory(menusDir) || isReserved(file.getFileName().toString()) || !Files.isRegularFile(file)) {
            return new SingleLoad(name, false, 0, 0);
        }
        ConfigurationNode globalPatterns = loadGlobalPatterns(menusDir);
        customPlaceholders.reload(loadGlobalPlaceholders(menusDir));
        List<String> loaded = new ArrayList<>();
        List<String> skipped = new ArrayList<>();
        loadOne(file, globalPatterns, loaded, skipped, new LinkedHashMap<>());
        return new SingleLoad(name, true, loaded.size(), skipped.size());
    }

    private static List<Path> confFiles(Stream<Path> entries) {
        return entries.filter(Files::isRegularFile)
                .filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".conf"))
                .filter(p -> !isReserved(p.getFileName().toString()))
                .sorted()
                .toList();
    }

    private static boolean isReserved(String fileName) {
        return fileName.equalsIgnoreCase(RESERVED_OPENERS_FILE)
                || fileName.equalsIgnoreCase(RESERVED_PATTERNS_FILE)
                || fileName.equalsIgnoreCase(RESERVED_PLACEHOLDERS_FILE);
    }

    private ConfigurationNode loadGlobalPatterns(Path menusDir) {
        Path file = menusDir.resolve(RESERVED_PATTERNS_FILE);
        if (!Files.isRegularFile(file)) {
            return CommentedConfigurationNode.root();
        }
        try {
            return HoconConfigurationLoader.builder().path(file).build().load().node("patterns");
        } catch (RuntimeException | java.io.IOException invalid) {
            log.warn("could not read shared menu patterns {} : {}", file, String.valueOf(invalid.getMessage()));
            return CommentedConfigurationNode.root();
        }
    }

    private Map<String, String> loadGlobalPlaceholders(Path menusDir) {
        Path file = menusDir.resolve(RESERVED_PLACEHOLDERS_FILE);
        if (!Files.isRegularFile(file)) {
            return Map.of();
        }
        try {
            ConfigurationNode node =
                    HoconConfigurationLoader.builder().path(file).build().load().node("placeholders");
            return readPlaceholderDefinitions(node);
        } catch (RuntimeException | java.io.IOException invalid) {
            log.warn("could not read custom menu placeholders {} : {}", file, String.valueOf(invalid.getMessage()));
            return Map.of();
        }
    }

    private static Map<String, String> readPlaceholderDefinitions(ConfigurationNode node) {
        Map<String, String> definitions = new LinkedHashMap<>();
        node.childrenMap().forEach((key, child) -> definitions.put(String.valueOf(key), child.getString("")));
        return definitions;
    }

    private void loadOne(
            Path file,
            ConfigurationNode globalPatterns,
            List<String> loaded,
            List<String> skipped,
            Map<String, OpenCommandSpec> openCommands) {
        String id = stripConf(file.getFileName().toString());
        MenuSpec spec;
        try {
            spec = specLoader.load(file, globalPatterns);
        } catch (MenuSpecException invalid) {
            log.warn("skipped menu {} : {}", id, String.valueOf(invalid.getMessage()));
            skipped.add(id);
            return;
        }
        List<String> missing = bindings.validate(List.of(spec));
        if (!missing.isEmpty()) {
            log.warn("skipped menu {} : references unknown ids {}", id, missing);
            skipped.add(id);
            return;
        }
        menus.registerSpec(id, spec);
        loaded.add(id);
        parseOpenCommand(file, id).ifPresent(command -> openCommands.put(id, command));
    }

    private Optional<OpenCommandSpec> parseOpenCommand(Path file, String menuId) {
        try {
            ConfigurationNode command =
                    HoconConfigurationLoader.builder().path(file).build().load().node("command");
            if (command.virtual() || command.isNull()) {
                return Optional.empty();
            }
            return Optional.of(new OpenCommandSpec(
                    command.node("name").getString(menuId),
                    stringList(command.node("aliases")),
                    optionalString(command.node("permission")),
                    optionalString(command.node("deny-message")),
                    command.node("console").getBoolean(false),
                    parseArguments(command.node("arguments"), menuId),
                    optionalString(command.node("usage"))));
        } catch (RuntimeException | java.io.IOException invalid) {
            log.warn("menu {} has an invalid command block : {}", menuId, String.valueOf(invalid.getMessage()));
            return Optional.empty();
        }
    }

    private List<ArgumentSpec> parseArguments(ConfigurationNode node, String menuId) {
        if (node.virtual() || node.isNull()) {
            return List.of();
        }
        List<ArgumentSpec> arguments = new ArrayList<>();
        for (ConfigurationNode entry : node.childrenList()) {
            String name = entry.node("name").getString("");
            if (name.isBlank()) {
                log.warn("menu {} declares a command argument with no name; skipping it", menuId);
                continue;
            }
            boolean greedy = entry.node("greedy").getBoolean(false);
            arguments.add(
                    new ArgumentSpec(name, argType(entry.node("type").getString("string"), menuId, name), greedy));
        }
        warnOnNonTerminalGreedy(arguments, menuId);
        return List.copyOf(arguments);
    }

    private void warnOnNonTerminalGreedy(List<ArgumentSpec> arguments, String menuId) {
        for (int i = 0; i < arguments.size() - 1; i++) {
            if (arguments.get(i).greedy()) {
                log.warn(
                        "menu {} command argument {} is greedy but not the last argument; greedy is only honoured "
                                + "on the final argument",
                        menuId,
                        arguments.get(i).name());
            }
        }
    }

    private ArgType argType(String token, String menuId, String argument) {
        return ArgType.parse(token).orElseGet(() -> {
            log.warn(
                    "menu {} command argument {} has unknown type '{}'; treating it as a string",
                    menuId,
                    argument,
                    token);
            return ArgType.STRING;
        });
    }

    private static List<String> stringList(ConfigurationNode node) {
        if (node.virtual() || node.isNull()) {
            return List.of();
        }
        try {
            @Nullable List<String> values = node.getList(String.class);
            return values == null ? List.of() : List.copyOf(values);
        } catch (org.spongepowered.configurate.serialize.SerializationException malformed) {
            return List.of();
        }
    }

    private static Optional<String> optionalString(ConfigurationNode node) {
        if (node.virtual() || node.isNull()) {
            return Optional.empty();
        }
        String value = node.getString("");
        return value.isBlank() ? Optional.empty() : Optional.of(value);
    }

    private static String stripConf(String fileName) {
        return fileName.substring(0, fileName.length() - ".conf".length());
    }
}
