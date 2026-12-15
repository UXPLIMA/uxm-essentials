package com.uxplima.uxmessentials.shared.adapter.outbound.papi;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BiFunction;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmlib.hook.placeholder.SharedPlaceholders;
import me.clip.placeholderapi.PlaceholderAPI;
import me.clip.placeholderapi.PlaceholderAPIPlugin;
import me.clip.placeholderapi.events.ExpansionUnregisterEvent;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class PlaceholderApiSupport {

    private static final String PLUGIN_NAME = "PlaceholderAPI";

    private PlaceholderApiSupport() {}

    public static boolean isPresent() {
        return Bukkit.getPluginManager().getPlugin(PLUGIN_NAME) != null;
    }

    public static Optional<Registration> registerExpansion(
            Plugin plugin, PlaceholderContexts contexts, String version, Logger log) {
        Objects.requireNonNull(plugin, "plugin");
        Objects.requireNonNull(contexts, "contexts");
        Objects.requireNonNull(version, "version");
        Objects.requireNonNull(log, "log");
        if (!isPresent() || contexts.isEmpty()) {
            return Optional.empty();
        }
        EssentialsAnswers answers = new EssentialsAnswers(new PlaceholderResolver(contexts));
        String prefix = PlaceholderRoute.sharedPrefix();
        Optional<Runnable> leave = SharedPlaceholders.join(plugin, prefix, answers.registry());
        if (leave.isPresent()) {
            log.info("event=papi_expansion_joined identifier={} prefix={}", SharedPlaceholders.IDENTIFIER, prefix);
        } else {
            log.warn(
                    "event=papi_expansion_not_joined identifier={} prefix={} note=the line before this one says why",
                    SharedPlaceholders.IDENTIFIER,
                    prefix);
        }
        List<UxmEssentialsExpansion> registered = new ArrayList<>();
        PlaceholderRoute legacy = PlaceholderRoute.legacy(log);
        String identifier = legacy.identifier();
        Optional<String> holder = foreignHolder(identifier);
        if (holder.isPresent()) {
            log.warn("event=papi_expansion_identifier_taken identifier={} holder={}", identifier, holder.get());
        } else {
            UxmEssentialsExpansion expansion = new UxmEssentialsExpansion(answers, version, legacy);
            if (expansion.register()) {
                log.info("event=papi_expansion_registered identifier={}", identifier);
                registered.add(expansion);
            } else {
                log.warn("event=papi_expansion_register_failed identifier={}", identifier);
            }
        }
        if (leave.isEmpty() && registered.isEmpty()) {
            return Optional.empty();
        }
        Registration registration = new Registration(plugin.getName(), prefix, leave.orElse(null), registered, log);
        registration.listen(plugin);
        return Optional.of(registration);
    }

    private static Optional<String> foreignHolder(String identifier) {
        return holder(identifier)
                .filter(expansion -> !(expansion instanceof UxmEssentialsExpansion))
                .map(expansion -> expansion.getName() + " by " + expansion.getAuthor());
    }

    private static Optional<PlaceholderExpansion> holder(String identifier) {
        return PlaceholderAPIPlugin.getInstance().getLocalExpansionManager().findExpansionByIdentifier(identifier);
    }

    public static UnaryOperator<String> markupBridge(java.util.UUID viewer) {
        Objects.requireNonNull(viewer, "viewer");
        if (!isPresent()) {
            return UnaryOperator.identity();
        }
        return markupBridge(viewer, PlaceholderAPI::setPlaceholders);
    }

    static UnaryOperator<String> markupBridge(java.util.UUID viewer, BiFunction<OfflinePlayer, String, String> fill) {
        return source -> MarkupPass.during(() -> expand(viewer, source, fill));
    }

    public static UnaryOperator<String> valueBridge(java.util.UUID viewer) {
        Objects.requireNonNull(viewer, "viewer");
        if (!isPresent()) {
            return UnaryOperator.identity();
        }
        return valueBridge(viewer, PlaceholderAPI::setPlaceholders);
    }

    static UnaryOperator<String> valueBridge(java.util.UUID viewer, BiFunction<OfflinePlayer, String, String> fill) {
        return source -> expand(viewer, source, fill);
    }

    static String expand(java.util.UUID viewer, String source, BiFunction<OfflinePlayer, String, String> fill) {
        if (!hasPlaceholder(source)) {
            return source;
        }
        OfflinePlayer player = Bukkit.getOfflinePlayer(viewer);
        return PlaceholderShield.around(text -> fill.apply(player, text)).apply(source);
    }

    public static UnaryOperator<String> relationalMarkupBridge(java.util.UUID viewer, java.util.UUID target) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(target, "target");
        if (!isPresent()) {
            return UnaryOperator.identity();
        }
        return source -> {
            if (!hasRelational(PlaceholderShield.withoutValues(source))) {
                return source;
            }
            Player one = Bukkit.getPlayer(viewer);
            Player two = Bukkit.getPlayer(target);
            return one == null || two == null
                    ? source
                    : MarkupPass.during(() -> PlaceholderShield.around(
                                    text -> PlaceholderAPI.setRelationalPlaceholders(one, two, text))
                            .apply(source));
        };
    }

    public static boolean hasRelational(String source) {
        Objects.requireNonNull(source, "source");
        return source.contains("%rel_");
    }

    public static UnaryOperator<String> globalMarkupBridge() {
        if (!isPresent()) {
            return UnaryOperator.identity();
        }
        UnaryOperator<String> fill =
                PlaceholderShield.around(text -> PlaceholderAPI.setPlaceholders((OfflinePlayer) null, text));
        return source -> hasPlaceholder(source) ? MarkupPass.during(() -> fill.apply(source)) : source;
    }

    public static boolean hasPlaceholder(String source) {
        Objects.requireNonNull(source, "source");
        String unmarked = PlaceholderShield.withoutValues(source);
        int open = unmarked.indexOf('%');
        return open >= 0 && unmarked.indexOf('%', open + 1) > open;
    }

    public static final class Registration implements AutoCloseable {

        private final String pluginName;
        private final String prefix;
        private final @Nullable Runnable leave;
        private final List<UxmEssentialsExpansion> expansions;
        private final Logger log;
        private final AtomicBoolean closing = new AtomicBoolean();
        private final Listener evictions = new Evictions(this);

        private Registration(
                String pluginName,
                String prefix,
                @Nullable Runnable leave,
                List<UxmEssentialsExpansion> expansions,
                Logger log) {
            this.pluginName = pluginName;
            this.prefix = prefix;
            this.leave = leave;
            this.expansions = List.copyOf(expansions);
            this.log = log;
        }

        private void listen(Plugin plugin) {
            Bukkit.getPluginManager().registerEvents(evictions, plugin);
        }

        public boolean answersCurrentForm() {
            if (leave == null || closing.get()) {
                return false;
            }
            return holder(SharedPlaceholders.IDENTIFIER)
                    .filter(shared -> shared instanceof Supplier<?> members
                            && members.get() instanceof Map<?, ?> table
                            && table.get(prefix) instanceof PlaceholderExpansion member
                            && pluginName.equalsIgnoreCase(member.getRequiredPlugin()))
                    .isPresent();
        }

        public boolean answersAny() {
            return answersCurrentForm() || expansions.stream().anyMatch(Registration::held);
        }

        private static boolean held(UxmEssentialsExpansion expansion) {
            return holder(expansion.getIdentifier())
                    .filter(current -> current == expansion)
                    .isPresent();
        }

        private void dropped(PlaceholderExpansion expansion) {
            if (closing.get() || expansions.stream().noneMatch(ours -> ours == expansion)) {
                return;
            }
            log.warn(
                    "event=papi_expansion_evicted identifier={} note=another plugin or PlaceholderAPI dropped it, so"
                            + " these placeholders read as written until the plugin is enabled again",
                    expansion.getIdentifier());
        }

        @Override
        public void close() {
            if (closing.getAndSet(true)) {
                return;
            }
            HandlerList.unregisterAll(evictions);
            if (leave != null) {
                leave.run();
                log.info("event=papi_expansion_left identifier={} prefix={}", SharedPlaceholders.IDENTIFIER, prefix);
            }
            for (UxmEssentialsExpansion expansion : expansions) {
                if (!held(expansion)) {
                    log.info("event=papi_expansion_not_ours identifier={}", expansion.getIdentifier());
                    continue;
                }
                expansion.unregister();
                log.info("event=papi_expansion_unregistered identifier={}", expansion.getIdentifier());
            }
        }
    }

    static final class Evictions implements Listener {

        private final Registration registration;

        private Evictions(Registration registration) {
            this.registration = registration;
        }

        @EventHandler
        public void onUnregister(ExpansionUnregisterEvent event) {
            registration.dropped(event.getExpansion());
        }
    }
}
