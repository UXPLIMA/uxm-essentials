package com.uxplima.uxmessentials.presence.application;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

import com.uxplima.uxmessentials.presence.application.port.NickDisplay;
import com.uxplima.uxmessentials.presence.application.port.NickRecords;
import com.uxplima.uxmessentials.presence.application.port.NickWrite;
import com.uxplima.uxmessentials.presence.domain.NickRules;
import com.uxplima.uxmessentials.presence.domain.NickState;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.PlayerNameRepository;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.application.settings.HeldPlayerState;
import com.uxplima.uxmessentials.shared.application.settings.HeldSettings;
import com.uxplima.uxmessentials.shared.domain.PlayerName;

public final class PlayerNicks {

    private static final int ACCOUNTS_READ = 8;
    private static final int RELEASE_ATTEMPTS = 3;

    private final HeldPlayerState<NickState> held;
    private final NickDisplay display;
    private final NickRecords records;
    private final PlayerNameRepository names;
    private final Logger log;
    private final Consumer<UUID> announce;

    public PlayerNicks(
            NickRecords records,
            PlayerNameRepository names,
            NickDisplay display,
            Scheduler scheduler,
            Logger log,
            Consumer<UUID> announce) {
        this.records = Objects.requireNonNull(records, "records");
        this.names = Objects.requireNonNull(names, "names");
        this.log = Objects.requireNonNull(log, "log");
        this.announce = Objects.requireNonNull(announce, "announce");
        this.display = Objects.requireNonNull(display, "display");
        this.held = new HeldPlayerState<>(
                "nick",
                new HeldPlayerState.Storage<>() {
                    @Override
                    public NickState read(UUID player) {
                        return records.read(player);
                    }

                    @Override
                    public void write(UUID player, NickState before, NickState after) {
                        throw new UnsupportedOperationException("a nick is claimed, not written through");
                    }
                },
                NickState.NONE,
                scheduler,
                log,
                player -> {},
                player -> display.show(player, held().get(player).value()));
    }

    private HeldPlayerState<NickState> held() {
        return held;
    }

    public HeldSettings settings() {
        return held;
    }

    public Optional<String> nickOf(UUID player) {
        return held.get(Objects.requireNonNull(player, "player")).value();
    }

    public Optional<NickState> stored(UUID player) {
        return held.stored(Objects.requireNonNull(player, "player"));
    }

    public void joined(UUID player) {
        display.show(Objects.requireNonNull(player, "player"), nickOf(player));
    }

    public NickWrite claim(UUID player, String nick) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(nick, "nick");
        if (namedByAnother(nick, player)) {
            return new NickWrite.Taken();
        }
        return write(player, records.read(player).version(), nick);
    }

    public NickWrite clear(UUID player) {
        Objects.requireNonNull(player, "player");
        NickState current = records.read(player);
        if (current.value().isEmpty()) {
            return new NickWrite.Written(current);
        }
        return write(player, current.version(), "");
    }

    public boolean adoptLegacy(UUID player, String accountName, String nick) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(accountName, "accountName");
        String trimmed = Objects.requireNonNull(nick, "nick").strip();
        if (!NickRules.allowed(trimmed, accountName)) {
            log.info("event=legacy_nick_dropped player={} reason=shape", player);
            return true;
        }
        NickState current = records.read(player);
        if (current.version() != 0L) {
            return true;
        }
        if (namedByAnother(trimmed, player)) {
            log.info("event=legacy_nick_dropped player={} reason=taken", player);
            return true;
        }
        if (write(player, 0L, trimmed) instanceof NickWrite.Taken) {
            log.info("event=legacy_nick_dropped player={} reason=taken", player);
        }
        return true;
    }

    public void nameJoined(UUID owner, String name) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(name, "name");
        for (UUID holder : records.holders(name)) {
            if (!holder.equals(owner)) {
                release(holder, name);
            }
        }
    }

    private void release(UUID holder, String name) {
        String wanted = name.strip().toLowerCase(Locale.ROOT);
        for (int attempt = 0; attempt < RELEASE_ATTEMPTS; attempt++) {
            NickState current = records.read(holder);
            if (!current.nick().toLowerCase(Locale.ROOT).equals(wanted)) {
                return;
            }
            if (write(holder, current.version(), "") instanceof NickWrite.Written) {
                log.info("event=nick_released player={} name={}", holder, name);
                return;
            }
        }
    }

    private NickWrite write(UUID player, long version, String nick) {
        NickWrite outcome = records.write(player, version, nick);
        if (outcome instanceof NickWrite.Written) {
            held.refresh(player);
            announce.accept(player);
        } else if (outcome instanceof NickWrite.Stale) {
            held.refresh(player);
        }
        return outcome;
    }

    private boolean namedByAnother(String nick, UUID owner) {
        for (PlayerName account : names.underName(nick, ACCOUNTS_READ)) {
            if (!account.uuid().equals(owner)) {
                return true;
            }
        }
        return false;
    }
}
