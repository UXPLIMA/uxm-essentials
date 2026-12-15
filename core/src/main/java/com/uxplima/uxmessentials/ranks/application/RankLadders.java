package com.uxplima.uxmessentials.ranks.application;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.uxplima.uxmessentials.ranks.domain.Rank;
import com.uxplima.uxmessentials.ranks.domain.RankId;
import com.uxplima.uxmessentials.ranks.domain.RankLadder;
import com.uxplima.uxmessentials.shared.application.port.ConfigStore;

public final class RankLadders {

    private static final String LADDER = "ranks";

    private RankLadders() {}

    public static RankLadder from(ConfigStore config) {
        Objects.requireNonNull(config, "config");
        List<Rank> ranks = new ArrayList<>();
        for (String id : config.getKeys(LADDER)) {
            ranks.add(readRank(config, id));
        }
        return RankLadder.of(ranks);
    }

    private static Rank readRank(ConfigStore config, String id) {
        String base = LADDER + "." + id;
        int order = config.getInt(base + ".order", 0);
        String displayName = config.getString(base + ".display-name", id);
        long cost = config.getLong(base + ".cost", 0L);
        List<String> requirements = config.getStringList(base + ".requirements", List.of());
        List<String> actions = config.getStringList(base + ".actions", List.of());
        return new Rank(RankId.of(id), order, displayName, cost, requirements, actions);
    }
}
