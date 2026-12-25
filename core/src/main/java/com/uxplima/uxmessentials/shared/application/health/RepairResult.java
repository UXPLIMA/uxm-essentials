package com.uxplima.uxmessentials.shared.application.health;

import java.util.List;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.message.MessageLine;

public record RepairResult(RepairStatus status, List<MessageLine> lines) {

    public RepairResult {
        Objects.requireNonNull(status, "status");
        lines = List.copyOf(Objects.requireNonNull(lines, "lines"));
    }

    public static RepairResult unchanged(List<MessageLine> lines) {
        return new RepairResult(RepairStatus.UNCHANGED, lines);
    }

    public static RepairResult repaired(List<MessageLine> lines) {
        return new RepairResult(RepairStatus.REPAIRED, lines);
    }

    public static RepairResult failed(MessageLine line) {
        return new RepairResult(RepairStatus.FAILED, List.of(line));
    }
}
