package com.uxplima.uxmessentials.shared.adapter.outbound.serverlinks;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiFunction;
import java.util.function.Function;

import org.bukkit.Server;
import org.bukkit.ServerLinks;
import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;

import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ServerLinksApplier {

    private final Server server;
    private final Scheduler scheduler;
    private final Logger log;
    private final BiFunction<UUID, String, Component> labels;
    private final Function<UUID, Locale> languages;

    private volatile List<ServerLinkSpec> applied = List.of();

    private final Map<UUID, Locale> sentIn = new ConcurrentHashMap<>();

    public ServerLinksApplier(
            Server server,
            Scheduler scheduler,
            Logger log,
            BiFunction<UUID, String, Component> labels,
            Function<UUID, Locale> languages) {
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.log = Objects.requireNonNull(log, "log");
        this.labels = Objects.requireNonNull(labels, "labels");
        this.languages = Objects.requireNonNull(languages, "languages");
    }

    public void apply(List<ServerLinksConfig.RawLink> raw) {
        Objects.requireNonNull(raw, "raw");
        List<ServerLinkSpec> specs = parseAll(raw);
        boolean hadOwn = !applied.isEmpty();
        applied = List.copyOf(specs);
        if (specs.isEmpty() && !hadOwn) {
            return;
        }
        scheduler.onGlobal(() -> push(specs));
    }

    public void reload(List<ServerLinksConfig.RawLink> raw) {
        apply(raw);
        scheduler.onGlobal(() -> {
            for (Player online : server.getOnlinePlayers()) {
                sendTo(online);
            }
        });
    }

    public void sendTo(Player player) {
        Objects.requireNonNull(player, "player");
        List<ServerLinkSpec> specs = applied;
        if (specs.stream().allMatch(spec -> spec.label() == null)) {
            return;
        }
        scheduler.onEntity(BukkitRefs.toRef(player), () -> {
            UUID reader = player.getUniqueId();
            sentIn.put(reader, languages.apply(reader));
            ServerLinks own = server.getServerLinks().copy();
            fill(own, specs, reader);
            player.sendLinks(own);
        });
    }

    public void resendWhereTheLanguageChanged() {
        if (applied.stream().allMatch(spec -> spec.label() == null)) {
            return;
        }
        for (Player online : server.getOnlinePlayers()) {
            UUID reader = online.getUniqueId();
            if (!languages.apply(reader).equals(sentIn.get(reader))) {
                sendTo(online);
            }
        }
    }

    public void forget(UUID player) {
        sentIn.remove(Objects.requireNonNull(player, "player"));
    }

    private List<ServerLinkSpec> parseAll(List<ServerLinksConfig.RawLink> raw) {
        List<ServerLinkSpec> specs = new ArrayList<>();
        for (ServerLinksConfig.RawLink entry : raw) {
            Optional<ServerLinkSpec> spec = ServerLinkSpec.parse(entry.type(), entry.label(), entry.url());
            if (spec.isPresent()) {
                specs.add(spec.get());
            } else {
                log.warn("skipping malformed server-link entry: {}", entry);
            }
        }
        return specs;
    }

    private void push(List<ServerLinkSpec> specs) {
        fill(server.getServerLinks(), specs, PlayerRef.SYSTEM_UUID);
        log.info("applied {} server link(s) to the 1.21+ pause menu", specs.size());
    }

    private void fill(ServerLinks links, List<ServerLinkSpec> specs, UUID reader) {
        for (ServerLinks.ServerLink existing : new ArrayList<>(links.getLinks())) {
            links.removeLink(existing);
        }
        for (ServerLinkSpec spec : specs) {
            if (spec.type() != null) {
                links.addLink(spec.type(), spec.url());
            } else {
                links.addLink(labels.apply(reader, Objects.requireNonNull(spec.label(), "label")), spec.url());
            }
        }
    }
}
