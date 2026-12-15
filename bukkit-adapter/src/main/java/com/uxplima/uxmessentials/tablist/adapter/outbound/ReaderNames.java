package com.uxplima.uxmessentials.tablist.adapter.outbound;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;

import com.uxplima.uxmessentials.shared.adapter.outbound.hud.ReaderText;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmlib.packet.tablist.PlayerInfoAction;
import com.uxplima.uxmlib.packet.tablist.PlayerInfoPackets;
import com.uxplima.uxmlib.packet.tablist.PlayerInfoState;
import com.uxplima.uxmlib.packet.tablist.PlayerInfoTransformer;
import com.uxplima.uxmlib.packet.tablist.PlayerInfoUpdates;
import com.uxplima.uxmlib.packet.tablist.PlayerInfoValue;
import com.uxplima.uxmlib.pipeline.PacketListener;
import com.uxplima.uxmlib.pipeline.PacketListenerRegistry;
import com.uxplima.uxmlib.pipeline.PacketVerdict;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class ReaderNames {

    @FunctionalInterface
    public interface Gate {
        boolean inject(Player viewer);

        default boolean eject(Player viewer) {
            return false;
        }
    }

    @FunctionalInterface
    interface Rewriter {
        @Nullable Object rewrite(Object packet, PlayerInfoTransformer transformer);
    }

    private record Held(Component everybody, Map<Locale, Component> byLanguage) {}

    private final ReaderText text;
    private final Function<UUID, Locale> languages;
    private final Gate gate;
    private final @Nullable PlayerInfoPackets packets;
    private final Logger log;
    private final Rewriter rewriter;

    private final Map<UUID, Held> held = new ConcurrentHashMap<>();

    private final Map<UUID, Locale> watched = new ConcurrentHashMap<>();

    public ReaderNames(
            ReaderText text,
            Function<UUID, Locale> languages,
            Gate gate,
            PacketListenerRegistry registry,
            @Nullable PlayerInfoPackets packets,
            Logger log) {
        this(text, languages, gate, registry, packets, log, PlayerInfoUpdates::rewrite);
    }

    ReaderNames(
            ReaderText text,
            Function<UUID, Locale> languages,
            Gate gate,
            PacketListenerRegistry registry,
            @Nullable PlayerInfoPackets packets,
            Logger log,
            Rewriter rewriter) {
        this.text = Objects.requireNonNull(text, "text");
        this.languages = Objects.requireNonNull(languages, "languages");
        this.gate = Objects.requireNonNull(gate, "gate");
        this.packets = packets;
        this.log = Objects.requireNonNull(log, "log");
        this.rewriter = Objects.requireNonNull(rewriter, "rewriter");
        Objects.requireNonNull(registry, "registry").register(new NameListener());
    }

    public ReaderText text() {
        return text;
    }

    public Map<Locale, UUID> readersByLanguage(Collection<? extends Player> viewers) {
        Map<Locale, UUID> readers = new LinkedHashMap<>();
        for (Player viewer : viewers) {
            readers.putIfAbsent(languages.apply(viewer.getUniqueId()), viewer.getUniqueId());
        }
        return readers;
    }

    public void hold(UUID target, Component everybody, Map<Locale, Component> byLanguage) {
        held.put(target, new Held(everybody, Map.copyOf(byLanguage)));
    }

    public void release(UUID target) {
        held.remove(target);
    }

    public void watch(Player viewer) {
        UUID id = viewer.getUniqueId();
        Locale language = languages.apply(id);
        Locale before = watched.put(id, language);
        if (before == null) {
            gate.inject(viewer);
        }
        if (!language.equals(before)) {
            sendHeld(viewer, language);
        }
    }

    public void forget(Player viewer) {
        UUID id = viewer.getUniqueId();
        held.remove(id);
        if (watched.remove(id) != null) {
            gate.eject(viewer);
        }
    }

    private void sendHeld(Player viewer, Locale language) {
        if (packets == null || held.isEmpty()) {
            return;
        }
        List<PlayerInfoValue<Component>> names = new ArrayList<>();
        held.forEach((target, copies) -> names.add(PlayerInfoValue.of(target, copyFor(copies, language))));
        packets.sendPacket(viewer, packets.displayNames(names));
    }

    private static Component copyFor(Held copies, Locale language) {
        return copies.byLanguage().getOrDefault(language, copies.everybody());
    }

    private final class NameListener implements PacketListener {

        @Override
        public PacketVerdict onSend(@Nullable UUID viewerId, Object packet) {
            if (viewerId == null || held.isEmpty()) {
                return PacketVerdict.pass();
            }
            Locale language = watched.get(viewerId);
            if (language == null) {
                return PacketVerdict.pass();
            }
            try {
                Object rewritten = rewriter.rewrite(packet, (state, actions) -> named(state, actions, language));
                return rewritten == null ? PacketVerdict.pass() : PacketVerdict.rewrite(rewritten);
            } catch (RuntimeException failure) {
                log.error("tab name rewrite failed for " + viewerId + "; forwarding original", failure);
                return PacketVerdict.pass();
            }
        }

        private PlayerInfoState named(PlayerInfoState state, Set<PlayerInfoAction> actions, Locale language) {
            if (!actions.contains(PlayerInfoAction.UPDATE_DISPLAY_NAME)) {
                return state;
            }
            Held copies = held.get(state.id());
            return copies == null ? state : state.withDisplayName(copyFor(copies, language));
        }
    }
}
