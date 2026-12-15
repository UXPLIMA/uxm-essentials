package com.uxplima.uxmessentials.ranks.domain;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public final class RankLadder {

    private final List<Rank> ranks;

    private RankLadder(List<Rank> ranks) {
        this.ranks = ranks;
    }

    public static RankLadder of(List<Rank> ranks) {
        Objects.requireNonNull(ranks, "ranks");
        Set<RankId> seen = new HashSet<>();
        for (Rank rank : ranks) {
            Objects.requireNonNull(rank, "rank");
            if (!seen.add(rank.id())) {
                throw new IllegalArgumentException("duplicate rank id: " + rank.id());
            }
        }
        List<Rank> sorted = new ArrayList<>(ranks);
        sorted.sort(Comparator.comparingInt(Rank::order));
        return new RankLadder(List.copyOf(sorted));
    }

    public Optional<Rank> first() {
        return ranks.isEmpty() ? Optional.empty() : Optional.of(ranks.get(0));
    }

    public Optional<Rank> rank(RankId id) {
        Objects.requireNonNull(id, "id");
        return ranks.stream().filter(rank -> rank.id().equals(id)).findFirst();
    }

    public boolean contains(RankId id) {
        return rank(id).isPresent();
    }

    public Optional<Rank> next(RankId id) {
        Objects.requireNonNull(id, "id");
        int index = indexOf(id);
        if (index < 0 || index + 1 >= ranks.size()) {
            return Optional.empty();
        }
        return Optional.of(ranks.get(index + 1));
    }

    public List<Rank> orderedFrom(RankId id) {
        Objects.requireNonNull(id, "id");
        int index = indexOf(id);
        return index < 0 ? List.of() : List.copyOf(ranks.subList(index, ranks.size()));
    }

    public List<Rank> ranks() {
        return ranks;
    }

    public boolean isEmpty() {
        return ranks.isEmpty();
    }

    private int indexOf(RankId id) {
        for (int i = 0; i < ranks.size(); i++) {
            if (ranks.get(i).id().equals(id)) {
                return i;
            }
        }
        return -1;
    }
}
