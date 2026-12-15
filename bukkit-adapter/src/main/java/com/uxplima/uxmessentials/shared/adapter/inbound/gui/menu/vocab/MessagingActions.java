package com.uxplima.uxmessentials.shared.adapter.inbound.gui.menu.vocab;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.title.Title;

import com.google.common.base.Splitter;
import com.uxplima.uxmessentials.shared.adapter.outbound.lookup.OnlineByName;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.StyledText;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.domain.message.TypedText;
import com.uxplima.uxmlib.advancement.AdvancementFrame;
import com.uxplima.uxmlib.advancement.Toast;
import com.uxplima.uxmlib.advancement.Toasts;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import org.jspecify.annotations.Nullable;

public final class MessagingActions {

    private static final long MILLIS_PER_TICK = 50L;

    private static volatile @Nullable Whispers whispers;

    private MessagingActions() {}

    @FunctionalInterface
    public interface Whispers {

        void send(Player from, String target, String text);
    }

    public static void bindWhispers(Whispers route) {
        whispers = Objects.requireNonNull(route, "route");
    }

    public static void unbindWhispers() {
        whispers = null;
    }

    public static void register(MenuBindings bindings, Toasts toasts, PlayerLookup players, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(toasts, "toasts");
        Objects.requireNonNull(players, "players");
        Objects.requireNonNull(log, "log");
        Consumer<MenuActionContext> whisper = safe("message-to", log, ctx -> whisper(ctx, players));
        bindings.action("message-to", whisper);
        bindings.action("whisper", whisper);
        bindings.action("broadcast", safe("broadcast", log, ctx -> Bukkit.broadcast(StyledText.render(ctx.textArg()))));
        bindings.action("broadcast-json", safe("broadcast-json", log, MessagingActions::broadcastJson));
        bindings.action("broadcast-legacy", safe("broadcast-legacy", log, MessagingActions::broadcastLegacy));
        Consumer<MenuActionContext> actionBar =
                safe("action-bar", log, ctx -> ctx.player().sendActionBar(StyledText.render(ctx.textArg())));
        bindings.action("action-bar", actionBar);
        bindings.action("actionbar", actionBar);
        bindings.action("title", safe("title", log, MessagingActions::title));
        bindings.action("toast", safe("toast", log, ctx -> toast(ctx, toasts)));
        bindings.action("log", safe("log", log, ctx -> log.info(ctx.arg())));
    }

    private static Consumer<MenuActionContext> safe(String action, Logger log, Consumer<MenuActionContext> body) {
        return ctx -> {
            try {
                body.accept(ctx);
            } catch (RuntimeException failure) {
                log.warn("event=menu_messaging_action_failed action={} value={}", action, ctx.arg());
            }
        };
    }

    private static void whisper(MenuActionContext ctx, PlayerLookup players) {
        ParsedWhisper parsed = ParsedWhisper.parse(ctx.textArg());
        if (parsed.target().isEmpty()) {
            return;
        }
        Player clicker = ctx.player();
        Player target = OnlineByName.player(players, parsed.target());
        Whispers route = whispers;
        if (route != null && !clicker.equals(target)) {
            route.send(clicker, parsed.target(), parsed.message());
            return;
        }
        if (target == null) {
            return;
        }
        target.sendMessage(StyledText.render(parsed.message()));
    }

    private static void broadcastJson(MenuActionContext ctx) {
        Bukkit.broadcast(GsonComponentSerializer.gson().deserialize(typedAs(ctx, TypedText::asJsonString)));
    }

    private static void broadcastLegacy(MenuActionContext ctx) {
        Bukkit.broadcast(
                LegacyComponentSerializer.legacyAmpersand().deserialize(typedAs(ctx, TypedText::withoutLegacyCodes)));
    }

    private static String typedAs(MenuActionContext ctx, UnaryOperator<String> escape) {
        return ctx.args(escape).getOrDefault("value", "");
    }

    private static void title(MenuActionContext ctx) {
        ParsedTitle parsed = ParsedTitle.parse(ctx.textArg());
        Component title = StyledText.render(parsed.title());
        Component subtitle = parsed.subtitle().isEmpty() ? Component.empty() : StyledText.render(parsed.subtitle());
        Title.Times times = Title.Times.times(
                Duration.ofMillis(parsed.fadeInTicks() * MILLIS_PER_TICK),
                Duration.ofMillis(parsed.stayTicks() * MILLIS_PER_TICK),
                Duration.ofMillis(parsed.fadeOutTicks() * MILLIS_PER_TICK));
        ctx.player().showTitle(Title.title(title, subtitle, times));
    }

    private static void toast(MenuActionContext ctx, Toasts toasts) {
        ParsedToast parsed = ParsedToast.parse(ctx.textArg());
        if (parsed.title().isBlank()) {
            return;
        }
        Material icon = Material.matchMaterial(parsed.icon());
        if (icon == null) {
            return;
        }
        Toast.Builder builder = Toast.builder()
                .icon(icon)
                .title(StyledText.render(parsed.title()))
                .frame(parseFrame(parsed.frame()));
        if (!parsed.description().isBlank()) {
            builder.description(StyledText.render(parsed.description()));
        }
        toasts.show(builder.build(), ctx.player());
    }

    private static AdvancementFrame parseFrame(String raw) {
        if (raw.isBlank()) {
            return AdvancementFrame.TASK;
        }
        try {
            return AdvancementFrame.valueOf(raw.strip().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException unknown) {
            return AdvancementFrame.TASK;
        }
    }

    public record ParsedWhisper(String target, String message) {

        public static ParsedWhisper parse(String value) {
            String trimmed = value.strip();
            if (trimmed.isEmpty()) {
                return new ParsedWhisper("", "");
            }
            String[] parts = trimmed.split("\\s+", 2);
            return new ParsedWhisper(parts[0], parts.length > 1 ? parts[1] : "");
        }
    }

    public record ParsedTitle(String title, String subtitle, int fadeInTicks, int stayTicks, int fadeOutTicks) {

        private static final int DEFAULT_FADE_IN = 10;
        private static final int DEFAULT_STAY = 70;
        private static final int DEFAULT_FADE_OUT = 20;

        public static ParsedTitle parse(String value) {
            int firstBar = value.indexOf('|');
            if (firstBar < 0) {
                return new ParsedTitle(value, "", DEFAULT_FADE_IN, DEFAULT_STAY, DEFAULT_FADE_OUT);
            }
            String title = value.substring(0, firstBar);
            String rest = value.substring(firstBar + 1);
            List<String> parts = new ArrayList<>(Splitter.on('|').splitToList(rest));
            if (parts.size() >= 4) {
                Integer fadeOut = trailingInt(parts);
                Integer stay = trailingInt(parts);
                Integer fadeIn = trailingInt(parts);
                if (fadeIn != null && stay != null && fadeOut != null) {
                    return new ParsedTitle(title, String.join("|", parts), fadeIn, stay, fadeOut);
                }
            }
            return new ParsedTitle(title, rest, DEFAULT_FADE_IN, DEFAULT_STAY, DEFAULT_FADE_OUT);
        }

        private static @Nullable Integer trailingInt(List<String> parts) {
            if (parts.isEmpty()) {
                return null;
            }
            try {
                int parsed = Integer.parseInt(parts.get(parts.size() - 1).strip());
                if (parsed < 0) {
                    return null;
                }
                parts.remove(parts.size() - 1);
                return parsed;
            } catch (NumberFormatException notANumber) {
                return null;
            }
        }
    }

    public record ParsedToast(String icon, String title, String description, String frame) {

        public static ParsedToast parse(String value) {
            List<String> parts = Splitter.on('|').splitToList(value);
            return new ParsedToast(segment(parts, 0), segment(parts, 1), segment(parts, 2), segment(parts, 3));
        }

        private static String segment(List<String> parts, int index) {
            return index < parts.size() ? parts.get(index).strip() : "";
        }
    }
}
