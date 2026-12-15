package com.uxplima.uxmessentials.rest;

import java.util.Map;
import java.util.Objects;
import java.util.logging.Logger;

import org.bukkit.command.CommandSender;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import com.uxplima.uxmessentials.api.bukkit.UxmEssentialsApi;

final class Replies {

    @FunctionalInterface
    interface Host {
        Component message(String key, Map<String, String> placeholders);
    }

    private static final Map<String, String> ENGLISH = Map.ofEntries(
            Map.entry("admin.rest.created", "<green>Token <label> created. It is shown once:"),
            Map.entry("admin.rest.exists", "<red>A token named <label> already exists."),
            Map.entry("admin.rest.no-scope", "<red>No scope in <scopes>. The scopes are <known>."),
            Map.entry("admin.rest.bad-label", "<red>A token needs a label."),
            Map.entry(
                    "admin.rest.list-empty",
                    "<gray>No API tokens yet. Make one with /uxmapi token create and a label."),
            Map.entry("admin.rest.list-header", "<green><count> API token(s):"),
            Map.entry("admin.rest.list-entry", "<gray>  <label>  [<scopes>]  <created>"),
            Map.entry("admin.rest.revoked", "<green>Token <label> revoked."),
            Map.entry("admin.rest.not-found", "<red>No token named <label>."),
            Map.entry("admin.rest.off", "<red>The REST API is not listening. Turn it on in <file> and restart."),
            Map.entry("admin.rest.listening", "<green>REST API listening on <bind>:<port>"),
            Map.entry("admin.rest.connections", "<gray>  <tokens> token(s), <streams> event stream(s) open"));

    private static final String SECRET = "admin.rest.secret";

    private final boolean hostSpeaks;

    Replies(boolean hostSpeaks, Logger log) {
        Objects.requireNonNull(log, "log");
        this.hostSpeaks = hostSpeaks;
        if (!hostSpeaks) {
            log.info("uxmEssentials is older than this add-on's message lines, so /uxmapi replies in English."
                    + " Update uxmEssentials to read them in each operator's language.");
        }
    }

    static boolean hostHasMessages() {
        try {
            UxmEssentialsApi.class.getMethod("message", CommandSender.class, String.class, Map.class);
            return true;
        } catch (NoSuchMethodException olderHost) {
            return false;
        }
    }

    Component line(Host host, String key, Map<String, String> placeholders) {
        Objects.requireNonNull(host, "host");
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(placeholders, "placeholders");
        return hostSpeaks ? host.message(key, placeholders) : english(key, placeholders);
    }

    private static Component english(String key, Map<String, String> placeholders) {
        if (key.equals(SECRET)) {
            String secret = placeholders.getOrDefault("secret", "");
            return Component.text(secret, NamedTextColor.YELLOW)
                    .clickEvent(ClickEvent.copyToClipboard(secret))
                    .hoverEvent(HoverEvent.showText(Component.text("Click to copy")));
        }
        TagResolver.Builder values = TagResolver.builder();
        placeholders.forEach((name, value) -> values.resolver(Placeholder.unparsed(name, value)));
        return MiniMessage.miniMessage().deserialize(ENGLISH.getOrDefault(key, key), values.build());
    }
}
