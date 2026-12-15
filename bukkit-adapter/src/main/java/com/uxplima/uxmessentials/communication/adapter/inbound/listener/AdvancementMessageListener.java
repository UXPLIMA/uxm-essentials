package com.uxplima.uxmessentials.communication.adapter.inbound.listener;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import java.util.function.Supplier;

import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerAdvancementDoneEvent;

import io.papermc.paper.advancement.AdvancementDisplay;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.kyori.adventure.translation.GlobalTranslator;

import com.uxplima.uxmessentials.communication.application.port.BroadcastOptOutStore;
import com.uxplima.uxmessentials.communication.domain.AdvancementFilter;
import com.uxplima.uxmessentials.communication.domain.AdvancementNoticeConfig;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRegistryKeys;
import com.uxplima.uxmessentials.shared.adapter.outbound.hud.ChannelBroadcaster;
import com.uxplima.uxmessentials.shared.adapter.outbound.hud.HudText;
import com.uxplima.uxmessentials.shared.adapter.outbound.papi.PlaceholderShield;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.StyledText;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class AdvancementMessageListener implements Listener {

    private static final PlainTextComponentSerializer PLAIN = PlainTextComponentSerializer.plainText();
    private static final String RECIPE_INFIX = ":recipes/";
    private final BooleanSupplier leftToChat;

    private final Supplier<AdvancementNoticeConfig> config;
    private final ChannelBroadcaster channels;
    private final BroadcastOptOutStore optOut;
    private final Predicate<Player> vanished;
    private final Scheduler scheduler;
    private final Locale locale;

    public AdvancementMessageListener(
            Supplier<AdvancementNoticeConfig> config,
            ChannelBroadcaster channels,
            BroadcastOptOutStore optOut,
            Predicate<Player> vanished,
            Scheduler scheduler,
            Locale locale,
            BooleanSupplier leftToChat) {
        this.config = Objects.requireNonNull(config, "config");
        this.channels = Objects.requireNonNull(channels, "channels");
        this.optOut = Objects.requireNonNull(optOut, "optOut");
        this.vanished = Objects.requireNonNull(vanished, "vanished");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.locale = Objects.requireNonNull(locale, "locale");
        this.leftToChat = Objects.requireNonNull(leftToChat, "leftToChat");
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onAdvancementReplaceTheLine(PlayerAdvancementDoneEvent event) {
        if (leftToChat.getAsBoolean()) {
            return;
        }
        if (announces(config.get(), event)) {
            event.message(null);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onAdvancement(PlayerAdvancementDoneEvent event) {
        if (leftToChat.getAsBoolean()) {
            return;
        }
        AdvancementNoticeConfig cfg = config.get();
        if (!announces(cfg, event)) {
            return;
        }
        Player earner = event.getPlayer();
        String key = event.getAdvancement().getKey().toString();
        @Nullable AdvancementDisplay display = event.getAdvancement().getDisplay();
        scheduler.onGlobal(() -> {
            if (vanished.test(earner)) {
                return;
            }
            String template = AdvancementFilter.templateFor(cfg, key);
            String earnerName = earner.getName();
            @Nullable Sound sound = cfg.sound().map(BukkitRegistryKeys::resolveSound).orElse(null);
            Map<Locale, Words> words = new ConcurrentHashMap<>();
            channels.broadcast(
                    viewer -> {
                        Words read = words.computeIfAbsent(readsIn(viewer), language -> Words.of(display, language));
                        return render(
                                viewer,
                                substitute(HudText.lineFor(viewer.getUniqueId(), template), earnerName, key, read));
                    },
                    cfg.channels(),
                    sound);
        });
    }

    private static boolean announces(AdvancementNoticeConfig cfg, PlayerAdvancementDoneEvent event) {
        String key = event.getAdvancement().getKey().toString();
        @Nullable AdvancementDisplay display = event.getAdvancement().getDisplay();
        boolean announceable = display != null && display.doesAnnounceToChat();
        return AdvancementFilter.shouldAnnounce(cfg, key, isRecipe(key), announceable);
    }

    private @Nullable Component render(Player viewer, String template) {
        PlayerRef who = BukkitRefs.toRef(viewer);
        if (!optOut.receivesBroadcasts(who)) {
            return null;
        }
        return HudText.render(who.uuid(), template);
    }

    private Locale readsIn(Player viewer) {
        Locale language = HudText.languageOf(viewer.getUniqueId());
        return Locale.ROOT.equals(language) ? locale : language;
    }

    static boolean isRecipe(String key) {
        return key.contains(RECIPE_INFIX);
    }

    static String substitute(String template, String player, String key, Words words) {
        return template.replace("{player}", PlaceholderShield.shield(StyledText.escape(player)))
                .replace("{advancement}", key)
                .replace("{title}", words.title())
                .replace("{description}", words.description());
    }

    record Words(String title, String description) {

        static Words of(@Nullable AdvancementDisplay display, Locale language) {
            if (display == null) {
                return new Words("", "");
            }
            return new Words(flatten(display.title(), language), flatten(display.description(), language));
        }
    }

    private static String flatten(Component component, Locale locale) {
        return PLAIN.serialize(GlobalTranslator.render(component, locale));
    }
}
