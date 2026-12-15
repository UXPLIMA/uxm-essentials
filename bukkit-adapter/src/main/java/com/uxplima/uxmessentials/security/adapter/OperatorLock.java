package com.uxplima.uxmessentials.security.adapter;

import java.time.Duration;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import org.bukkit.OfflinePlayer;
import org.bukkit.Server;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.security.domain.OperatorList;
import com.uxplima.uxmessentials.security.domain.SecurityMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandFeedback;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.StyledText;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.NameCase;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class OperatorLock {

    private static final Duration SWEEP_PERIOD = Duration.ofSeconds(5);

    private static final Duration AFTER_COMMAND = Duration.ofMillis(50);

    private final Server server;
    private final Scheduler scheduler;
    private final Messages messages;
    private final MessageSink sink;
    private final Logger log;
    private final Supplier<NameCase> names;
    private volatile OperatorList list;

    public OperatorLock(
            Server server,
            Scheduler scheduler,
            Messages messages,
            MessageSink sink,
            Logger log,
            Supplier<NameCase> names,
            OperatorList list) {
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.sink = Objects.requireNonNull(sink, "sink");
        this.log = Objects.requireNonNull(log, "log");
        this.names = Objects.requireNonNull(names, "names");
        this.list = Objects.requireNonNull(list, "list");
    }

    public void replace(OperatorList next) {
        this.list = Objects.requireNonNull(next, "next");
    }

    public boolean enforce(Player player) {
        OperatorList current = list;
        if (!current.enabled()
                || !player.isOp()
                || current.permits(player.getUniqueId(), player.getName(), names.get())) {
            return false;
        }
        player.setOp(false);
        log.warn(
                "event=operator_not_allowed player={} uuid={} action=deop_kick",
                player.getName(),
                player.getUniqueId());
        PlayerRef who = BukkitRefs.toRef(player);
        player.kick(
                StyledText.render(messages.resolve(who, SecurityMessageKey.SECURITY_OPERATORS_NOT_ALLOWED, Map.of())));
        return true;
    }

    public boolean refuses(CommandSender sender, String command) {
        Optional<String> target = opTarget(command);
        if (target.isEmpty()) {
            return false;
        }
        PlayerRef who = CommandFeedback.refOf(sender);
        Optional<String> otherSpelling = anotherCase(target.get());
        if (otherSpelling.isPresent()) {
            sink.deliver(
                    who,
                    messages.resolve(
                            who,
                            SecurityMessageKey.SECURITY_OPERATORS_OTHER_SPELLING,
                            Map.of("player", target.get(), "match", otherSpelling.get())));
            return true;
        }
        OperatorList current = list;
        if (!current.enabled() || (!target.get().startsWith("@") && permitted(current, target.get()))) {
            return false;
        }
        sink.deliver(
                who,
                messages.resolve(who, SecurityMessageKey.SECURITY_OPERATORS_REFUSED, Map.of("player", target.get())));
        return true;
    }

    public AutoCloseable startSweep() {
        return scheduler.repeatGlobal(this::sweep, SWEEP_PERIOD, SWEEP_PERIOD);
    }

    public void sweepSoon() {
        if (list.enabled()) {
            scheduler.laterGlobal(AFTER_COMMAND, this::sweep);
        }
    }

    private void sweep() {
        if (!list.enabled()) {
            return;
        }
        for (Player player : server.getOnlinePlayers()) {
            if (player.isOp()) {
                scheduler.onEntity(BukkitRefs.toRef(player), () -> enforce(player));
            }
        }
    }

    private Optional<String> anotherCase(String name) {
        if (name.startsWith("@") || names.get() != NameCase.SENSITIVE) {
            return Optional.empty();
        }
        Player online = server.getPlayerExact(name);
        if (online != null) {
            return online.getName().equals(name) ? Optional.empty() : Optional.of(online.getName());
        }
        OfflinePlayer cached = server.getOfflinePlayerIfCached(name);
        String spelled = cached == null ? null : cached.getName();
        return spelled == null || spelled.equals(name) ? Optional.empty() : Optional.of(spelled);
    }

    private boolean permitted(OperatorList current, String name) {
        NameCase nameCase = names.get();
        OfflinePlayer known = server.getOfflinePlayerIfCached(name);
        @Nullable UUID id = known == null ? null : known.getUniqueId();
        if (nameCase == NameCase.SENSITIVE && known != null && !name.equals(known.getName())) {
            id = null;
        }
        return current.permits(id, name, nameCase);
    }

    static Optional<String> opTarget(String command) {
        String body = command.strip();
        if (body.startsWith("/")) {
            body = body.substring(1);
        }
        String[] words = body.split("\\s+", -1);
        int at = 0;
        while (at < words.length) {
            String root = unqualified(words[at]);
            if (root.equals("op")) {
                return at + 1 < words.length ? Optional.of(words[at + 1]) : Optional.empty();
            }
            if (!root.equals("execute")) {
                return Optional.empty();
            }
            int run = at + 1;
            while (run < words.length && !words[run].equalsIgnoreCase("run")) {
                run++;
            }
            at = run + 1;
        }
        return Optional.empty();
    }

    private static String unqualified(String word) {
        String lower = word.toLowerCase(Locale.ROOT);
        int colon = lower.indexOf(':');
        return colon < 0 ? lower : lower.substring(colon + 1);
    }
}
