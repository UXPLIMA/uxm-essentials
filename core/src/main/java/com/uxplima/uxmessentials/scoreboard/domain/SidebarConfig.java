package com.uxplima.uxmessentials.scoreboard.domain;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.display.ConditionContext;

public record SidebarConfig(List<SidebarBoard> boards) {

    public SidebarConfig {
        Objects.requireNonNull(boards, "boards");
        boards = List.copyOf(boards);
    }

    public static SidebarConfig empty() {
        return new SidebarConfig(List.of());
    }

    public Optional<SidebarBoard> select(ConditionContext ctx) {
        Objects.requireNonNull(ctx, "ctx");
        SidebarBoard best = null;
        for (SidebarBoard board : boards) {
            if (!board.condition().matches(ctx)) {
                continue;
            }
            if (best == null || board.priority() > best.priority()) {
                best = board;
            }
        }
        return Optional.ofNullable(best);
    }
}
