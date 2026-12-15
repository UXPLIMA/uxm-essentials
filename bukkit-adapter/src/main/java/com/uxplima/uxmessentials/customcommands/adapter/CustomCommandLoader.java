package com.uxplima.uxmessentials.customcommands.adapter;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

import com.uxplima.uxmessentials.customcommands.domain.ActionChain;
import com.uxplima.uxmessentials.customcommands.domain.ArgumentKind;
import com.uxplima.uxmessentials.customcommands.domain.ArgumentList;
import com.uxplima.uxmessentials.customcommands.domain.CommandArgument;
import com.uxplima.uxmessentials.customcommands.domain.CommandDuration;
import com.uxplima.uxmessentials.customcommands.domain.CommandLiteral;
import com.uxplima.uxmessentials.customcommands.domain.CustomCommand;
import com.uxplima.uxmessentials.customcommands.domain.CustomCommandCatalog;
import com.uxplima.uxmessentials.customcommands.domain.CustomCommandId;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.ArgumentSpec;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.ArgumentSpec.ArgType;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.hocon.HoconConfigurationLoader;

public final class CustomCommandLoader {

    private static final boolean CONSOLE_ALLOWED_DEFAULT = true;

    private final Logger log;

    public CustomCommandLoader(Logger log) {
        this.log = Objects.requireNonNull(log, "log");
    }

    public record LoadResult(
            CustomCommandCatalog.Loaded catalog,
            Map<String, List<ArgumentSpec>> argumentSpecs,
            List<String> skipped,
            List<String> warnings) {

        public LoadResult {
            Objects.requireNonNull(catalog, "catalog");
            argumentSpecs = Map.copyOf(Objects.requireNonNull(argumentSpecs, "argumentSpecs"));
            skipped = List.copyOf(Objects.requireNonNull(skipped, "skipped"));
            warnings = List.copyOf(Objects.requireNonNull(warnings, "warnings"));
        }

        public static LoadResult empty() {
            return new LoadResult(CustomCommandCatalog.Loaded.empty(), Map.of(), List.of(), List.of());
        }
    }

    public LoadResult loadFrom(Path directory, ActionChain.ChainLimits limits) {
        Objects.requireNonNull(directory, "directory");
        Objects.requireNonNull(limits, "limits");
        if (!Files.isDirectory(directory)) {
            return LoadResult.empty();
        }
        List<Path> files;
        try (Stream<Path> entries = Files.list(directory)) {
            files = confFiles(entries);
        } catch (IOException failure) {
            log.warn(
                    "could not list custom command directory {} : {}", directory, String.valueOf(failure.getMessage()));
            return LoadResult.empty();
        }
        return read(files, limits);
    }

    public LoadResult loadOne(Path file, ActionChain.ChainLimits limits) {
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(limits, "limits");
        if (!Files.isRegularFile(file)) {
            return LoadResult.empty();
        }
        return read(List.of(file), limits);
    }

    private LoadResult read(List<Path> files, ActionChain.ChainLimits limits) {
        List<CustomCommand> commands = new ArrayList<>();
        List<String> skipped = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        for (Path file : files) {
            readOne(file, limits, warnings).ifPresentOrElse(commands::add, () -> skipped.add(idOf(file)));
        }
        CustomCommandCatalog.Loaded catalog = CustomCommandCatalog.of(commands);
        catalog.warnings().forEach(warning -> {
            warnings.add(warning);
            log.warn("custom commands: {}", warning);
        });
        Map<String, List<ArgumentSpec>> specs = new LinkedHashMap<>();
        for (CustomCommand command : catalog.commands()) {
            specs.put(command.id().value(), specsFor(command));
        }
        log.info("loaded {} custom commands, skipped {}", catalog.commands().size(), skipped.size());
        return new LoadResult(catalog, specs, skipped, warnings);
    }

    private Optional<CustomCommand> readOne(Path file, ActionChain.ChainLimits limits, List<String> warnings) {
        String id = idOf(file);
        if (!CustomCommandId.valid(id)) {
            warn(warnings, id, "the file name is not a usable command id");
            return Optional.empty();
        }
        try {
            ConfigurationNode root =
                    HoconConfigurationLoader.builder().path(file).build().load();
            return Optional.of(parse(CustomCommandId.of(id), root, limits, warnings));
        } catch (ConfigurateException | IllegalArgumentException invalid) {
            warn(warnings, id, String.valueOf(invalid.getMessage()));
            return Optional.empty();
        }
    }

    private CustomCommand parse(
            CustomCommandId id, ConfigurationNode root, ActionChain.ChainLimits limits, List<String> warnings) {
        ConfigurationNode command = root.node("command");
        CommandLiteral literal = literal(id, command, warnings);
        List<CommandArgument> arguments = arguments(id, root.node("arguments"), warnings);
        List<String> problems = ArgumentList.validate(arguments);
        if (!problems.isEmpty()) {
            throw new IllegalArgumentException(String.join("; ", problems));
        }
        ActionChain actions = actions(id, root, limits, warnings);
        ActionChain deny = ActionChain.of(strings(root.node("requirement-deny")), limits);
        deny.warnings().forEach(warning -> warn(warnings, id.value(), warning));
        return new CustomCommand(
                id,
                literal,
                optionalText(command.node("permission")),
                optionalText(command.node("deny-message")),
                command.node("console").getBoolean(CONSOLE_ALLOWED_DEFAULT),
                optionalText(command.node("description")).orElseGet(id::value),
                optionalText(command.node("usage")),
                duration(id, command.node("cooldown"), warnings),
                duration(id, command.node("warmup"), warnings),
                cost(id, command.node("cost"), warnings),
                arguments,
                strings(root.node("requirements")),
                deny,
                actions);
    }

    private CommandLiteral literal(CustomCommandId id, ConfigurationNode command, List<String> warnings) {
        String name = optionalText(command.node("name")).orElseGet(id::value);
        if (!CommandLiteral.validWord(name)) {
            throw new IllegalArgumentException("the command name '" + name + "' is not a usable command word");
        }
        List<String> aliases = words(id, strings(command.node("aliases")), warnings);
        Map<String, List<String>> localized = new LinkedHashMap<>();
        command.node("localized-aliases").childrenMap().forEach((locale, node) -> {
            List<String> kept = words(id, strings(node), warnings);
            if (!kept.isEmpty()) {
                localized.put(String.valueOf(locale).toLowerCase(Locale.ROOT), kept);
            }
        });
        return new CommandLiteral(name, aliases, localized);
    }

    private List<String> words(CustomCommandId id, List<String> candidates, List<String> warnings) {
        List<String> kept = new ArrayList<>();
        for (String candidate : candidates) {
            if (CommandLiteral.validWord(candidate)) {
                kept.add(candidate.toLowerCase(Locale.ROOT));
            } else {
                warn(warnings, id.value(), "dropping the unusable command word '" + candidate + "'");
            }
        }
        return kept;
    }

    private List<CommandArgument> arguments(CustomCommandId id, ConfigurationNode node, List<String> warnings) {
        List<CommandArgument> arguments = new ArrayList<>();
        for (ConfigurationNode child : node.childrenList()) {
            String name = optionalText(child.node("name"))
                    .orElseThrow(() -> new IllegalArgumentException("an argument declares no name"));
            String type = child.node("type").getString("string");
            ArgumentKind kind = ArgumentKind.parse(type).orElseGet(() -> {
                warn(warnings, id.value(), "the argument type '" + type + "' is unknown, reading it as a word");
                return ArgumentKind.STRING;
            });
            arguments.add(new CommandArgument(
                    name,
                    kind,
                    child.node("optional").getBoolean(false),
                    ArgumentKind.isRestToken(type),
                    bound(child.node("min")),
                    bound(child.node("max")),
                    textInCommands(id, name, child.node("in-commands"), warnings)));
        }
        return arguments;
    }

    private ActionChain actions(
            CustomCommandId id, ConfigurationNode root, ActionChain.ChainLimits limits, List<String> warnings) {
        Optional<String> alias = optionalText(root.node("alias"));
        List<String> declared = strings(root.node("actions"));
        if (alias.isPresent() && !declared.isEmpty()) {
            throw new IllegalArgumentException("it declares both 'alias' and 'actions'");
        }
        List<String> tokens = alias.map(CustomCommandLoader::aliasChain).orElse(declared);
        ActionChain chain = ActionChain.of(tokens, limits);
        chain.warnings().forEach(warning -> warn(warnings, id.value(), warning));
        return chain;
    }

    private static List<String> aliasChain(String alias) {
        String target = alias.strip();
        if (target.startsWith("/")) {
            target = target.substring(1);
        }
        return List.of("command:" + target + " %args%");
    }

    public static List<ArgumentSpec> specsFor(CustomCommand command) {
        Objects.requireNonNull(command, "command");
        List<ArgumentSpec> specs = new ArrayList<>();
        for (CommandArgument argument : command.arguments()) {
            specs.add(new ArgumentSpec(
                    argument.name(),
                    typeOf(argument.kind()),
                    argument.rest(),
                    argument.optional(),
                    argument.min(),
                    argument.max()));
        }
        return List.copyOf(specs);
    }

    private static ArgType typeOf(ArgumentKind kind) {
        return switch (kind) {
            case STRING -> ArgType.STRING;
            case INT -> ArgType.INT;
            case DOUBLE -> ArgType.DOUBLE;
            case BOOL -> ArgType.BOOL;
            case MATERIAL -> ArgType.MATERIAL;
            case WORLD -> ArgType.WORLD;
            case ONLINE_PLAYER -> ArgType.ONLINE_PLAYER;
            case PLAYER -> ArgType.PLAYER;
        };
    }

    private Duration duration(CustomCommandId id, ConfigurationNode node, List<String> warnings) {
        String raw = node.getString();
        if (raw == null || raw.isBlank()) {
            return Duration.ZERO;
        }
        return CommandDuration.parse(raw).orElseGet(() -> {
            warn(warnings, id.value(), "the duration '" + raw + "' is unreadable, treating it as none");
            return Duration.ZERO;
        });
    }

    private double cost(CustomCommandId id, ConfigurationNode node, List<String> warnings) {
        double declared = node.getDouble(0);
        if (declared < 0) {
            warn(warnings, id.value(), "the cost " + declared + " is negative, treating it as free");
            return 0;
        }
        return declared;
    }

    private boolean textInCommands(CustomCommandId id, String argument, ConfigurationNode node, List<String> warnings) {
        String value = node.getString("word").strip().toLowerCase(Locale.ROOT);
        if (value.equals("text")) {
            return true;
        }
        if (!value.equals("word")) {
            warn(
                    warnings,
                    id.value(),
                    "argument '" + argument + "' has in-commands '" + value + "', reading it as word");
        }
        return false;
    }

    private static Optional<Double> bound(ConfigurationNode node) {
        return node.virtual() || node.empty() ? Optional.empty() : Optional.of(node.getDouble());
    }

    private static Optional<String> optionalText(ConfigurationNode node) {
        String raw = node.getString();
        return raw == null || raw.isBlank() ? Optional.empty() : Optional.of(raw.strip());
    }

    private static List<String> strings(ConfigurationNode node) {
        List<String> values = new ArrayList<>();
        for (ConfigurationNode child : node.childrenList()) {
            String value = child.getString();
            if (value != null) {
                values.add(value);
            }
        }
        return values;
    }

    private static List<Path> confFiles(Stream<Path> entries) {
        return entries.filter(Files::isRegularFile)
                .filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".conf"))
                .sorted()
                .toList();
    }

    private static String idOf(Path file) {
        String name = file.getFileName().toString();
        int dot = name.lastIndexOf('.');
        return dot < 0 ? name : name.substring(0, dot);
    }

    private void warn(List<String> warnings, String id, String detail) {
        warnings.add(id + ": " + detail);
        log.warn("custom command '{}': {}", id, detail);
    }
}
