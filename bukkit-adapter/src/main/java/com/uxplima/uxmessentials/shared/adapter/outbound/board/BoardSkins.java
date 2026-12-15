package com.uxplima.uxmessentials.shared.adapter.outbound.board;

import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

import com.uxplima.uxmessentials.shared.domain.SkinTexture;
import com.uxplima.uxmlib.board.Board;
import com.uxplima.uxmlib.board.BoardPeriod;
import com.uxplima.uxmlib.board.Leaderboard;
import com.uxplima.uxmlib.board.StoredSkin;

public final class BoardSkins {

    private static final int MOJANG_UUID_VERSION = 4;

    private final Map<UUID, StoredSkin> held = new ConcurrentHashMap<>();
    private final Set<UUID> here = ConcurrentHashMap.newKeySet();
    private volatile Set<UUID> shown = Set.of();

    public Optional<StoredSkin> of(UUID player) {
        return Optional.ofNullable(held.get(Objects.requireNonNull(player, "player")));
    }

    public void arrived(UUID player, Optional<SkinTexture> worn) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(worn, "worn");
        here.add(player);
        worn.ifPresent(texture -> wears(player, texture));
    }

    public void wears(UUID player, SkinTexture texture) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(texture, "texture");
        if (drawnBySkin(player)) {
            held.put(player, new StoredSkin(texture.value(), texture.signature()));
        }
    }

    public void left(UUID player) {
        Objects.requireNonNull(player, "player");
        here.remove(player);
        if (!shown.contains(player)) {
            held.remove(player);
        }
    }

    public void warm(Set<UUID> holders, Function<UUID, Optional<SkinTexture>> stored) {
        Objects.requireNonNull(holders, "holders");
        Objects.requireNonNull(stored, "stored");
        Set<UUID> kept = Set.copyOf(holders);
        shown = kept;
        for (UUID holder : kept) {
            if (drawnBySkin(holder) && !here.contains(holder)) {
                stored.apply(holder)
                        .ifPresent(texture -> held.put(holder, new StoredSkin(texture.value(), texture.signature())));
            }
        }
        held.keySet().removeIf(player -> !kept.contains(player) && !here.contains(player));
    }

    public static Set<UUID> shownOn(Leaderboard leaderboard, int size) {
        Objects.requireNonNull(leaderboard, "leaderboard");
        Set<UUID> shown = new HashSet<>();
        for (Board board : leaderboard.boards()) {
            for (BoardPeriod period : BoardPeriod.values()) {
                if (!leaderboard.runs(board, period)) {
                    continue;
                }
                for (int place = 1; place <= size; place++) {
                    Optional<Leaderboard.Row> row = leaderboard.at(board, period, place);
                    if (row.isEmpty()) {
                        break;
                    }
                    shown.add(row.get().player());
                }
            }
        }
        return shown;
    }

    private static boolean drawnBySkin(UUID player) {
        return player.version() != MOJANG_UUID_VERSION;
    }
}
