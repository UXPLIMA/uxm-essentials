package com.uxplima.uxmessentials.playerstate.domain;

import java.util.Locale;
import java.util.Optional;

public record ExperienceChange(Op op, Unit unit, long amount) {

    public enum Op {
        GET,
        SET,
        GIVE,
        TAKE,
        RESET
    }

    public enum Unit {
        POINTS,
        LEVELS
    }

    public ExperienceChange {
        if (op == null) {
            throw new IllegalArgumentException("op");
        }
        if (unit == null) {
            throw new IllegalArgumentException("unit");
        }
        if (amount < 0L) {
            throw new IllegalArgumentException("amount must not be negative: " + amount);
        }
    }

    public static ExperienceChange get() {
        return new ExperienceChange(Op.GET, Unit.POINTS, 0L);
    }

    public static ExperienceChange reset() {
        return new ExperienceChange(Op.RESET, Unit.POINTS, 0L);
    }

    public boolean mutates() {
        return op != Op.GET;
    }

    public long resolve(long current) {
        long next =
                switch (op) {
                    case GET -> current;
                    case SET -> amount;
                    case GIVE -> current + amount;
                    case TAKE -> current - amount;
                    case RESET -> 0L;
                };
        return Math.max(0L, next);
    }

    public static Optional<Op> parseOp(String raw) {
        if (raw == null) {
            return Optional.empty();
        }
        return switch (raw.strip().toLowerCase(Locale.ROOT)) {
            case "get" -> Optional.of(Op.GET);
            case "set" -> Optional.of(Op.SET);
            case "give", "add" -> Optional.of(Op.GIVE);
            case "take", "remove" -> Optional.of(Op.TAKE);
            case "reset", "clear" -> Optional.of(Op.RESET);
            default -> Optional.empty();
        };
    }
}
