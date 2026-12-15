package com.uxplima.uxmessentials.velocity.commandcontrol;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import com.uxplima.uxmessentials.shared.application.message.CatalogLine;
import com.uxplima.uxmessentials.shared.application.port.ConfigStore;
import com.uxplima.uxmessentials.shared.display.ShippedColours;
import org.jspecify.annotations.Nullable;

public record ProxyCommandMessages(
        String unknownCommand,
        String noPermission,
        String pluginHidden,
        String spamKick,
        String spamBlocked,
        String spamWarn,
        ProxyCatalog catalog) {

    static final String UNKNOWN_COMMAND = "@proxy.command.unknown";

    static final String NO_PERMISSION = "@proxy.command.no-permission";
    static final String PLUGIN_HIDDEN = "@proxy.command.hidden";
    static final String SPAM_KICK = "@proxy.command.spam-kick";
    static final String SPAM_BLOCKED = "@proxy.command.spam-blocked";
    static final String SPAM_WARN = "@proxy.command.spam-warn";

    private static final Map<String, String> SHIPPED = Map.of(
            UNKNOWN_COMMAND, "<red>Unknown command. Type /help for a list of commands.",
            NO_PERMISSION, "<red>You do not have permission to use that command.",
            PLUGIN_HIDDEN, "<red>Unknown command. Type /help for a list of commands.",
            SPAM_KICK, "<red>You are sending commands too quickly.",
            SPAM_BLOCKED, "<red>You are sending commands too quickly. Please slow down.",
            SPAM_WARN, "<yellow>You are sending commands quickly, please slow down.");

    private static final Pattern ARGUMENT = Pattern.compile("\\{([A-Za-z0-9_.-]+)\\}");

    private static final TagResolver ROLES = TagResolver.resolver(ShippedColours.roles().entrySet().stream()
            .map(role -> Placeholder.styling(
                    role.getKey(), Objects.requireNonNull(TextColor.fromHexString(role.getValue()))))
            .toList());

    public ProxyCommandMessages {
        Objects.requireNonNull(unknownCommand, "unknownCommand");
        Objects.requireNonNull(noPermission, "noPermission");
        Objects.requireNonNull(pluginHidden, "pluginHidden");
        Objects.requireNonNull(spamKick, "spamKick");
        Objects.requireNonNull(spamBlocked, "spamBlocked");
        Objects.requireNonNull(spamWarn, "spamWarn");
        Objects.requireNonNull(catalog, "catalog");
    }

    public static ProxyCommandMessages from(ConfigStore config, ProxyCatalog catalog, Consumer<String> notice) {
        Objects.requireNonNull(config, "config");
        Objects.requireNonNull(notice, "notice");
        List<String> retired = new ArrayList<>();
        ProxyCommandMessages messages = new ProxyCommandMessages(
                read(config, "messages.unknown-command", UNKNOWN_COMMAND, retired),
                read(config, "messages.no-permission", NO_PERMISSION, retired),
                read(config, "messages.plugin-hidden", PLUGIN_HIDDEN, retired),
                read(config, "messages.spam-kick", SPAM_KICK, retired),
                read(config, "messages.spam-blocked", SPAM_BLOCKED, retired),
                read(config, "messages.spam-warn", SPAM_WARN, retired),
                catalog);
        if (!retired.isEmpty()) {
            notice.accept("config.conf still holds the shipped English command-control lines " + retired
                    + "; reading them from messages/messages_<lang>.conf instead, in each player's language. Write your"
                    + " own line there to keep one of your own.");
        }
        return messages;
    }

    public Optional<Component> deny(boolean useUnknownCommandMessage, @Nullable Locale locale) {
        return render(useUnknownCommandMessage ? unknownCommand : noPermission, locale);
    }

    public Optional<Component> pluginHiddenComponent(@Nullable Locale locale) {
        return render(pluginHidden, locale);
    }

    public Optional<Component> spamKickComponent(@Nullable Locale locale) {
        return render(spamKick, locale);
    }

    public Optional<Component> spamBlockedComponent(@Nullable Locale locale) {
        return render(spamBlocked, locale);
    }

    public Optional<Component> spamWarnComponent(@Nullable Locale locale) {
        return render(spamWarn, locale);
    }

    public static Component styled(String line) {
        Objects.requireNonNull(line, "line");
        return MiniMessage.miniMessage().deserialize(line, ROLES);
    }

    private Optional<Component> render(String raw, @Nullable Locale locale) {
        String source = CatalogLine.parse(raw)
                .filter(reference -> catalog.declares(reference.key()))
                .map(reference -> fill(catalog.line(locale, reference.key()), reference.arguments()))
                .orElse(raw);
        if (source.isBlank()) {
            return Optional.empty();
        }
        return Optional.of(MiniMessage.miniMessage().deserialize(source, ROLES));
    }

    private static String fill(String template, Map<String, String> arguments) {
        return ARGUMENT.matcher(template)
                .replaceAll(token -> Matcher.quoteReplacement(arguments.getOrDefault(token.group(1), token.group())));
    }

    private static String read(ConfigStore config, String path, String shipped, List<String> retired) {
        String value = config.getString(path, shipped);
        if (value.equals(SHIPPED.get(shipped))) {
            retired.add(path);
            return shipped;
        }
        return value;
    }
}
