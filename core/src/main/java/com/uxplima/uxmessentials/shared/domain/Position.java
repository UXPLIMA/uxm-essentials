package com.uxplima.uxmessentials.shared.domain;

import java.util.Objects;

public record Position(WorldRef world, double x, double y, double z, float yaw, float pitch) {

    public Position {
        Objects.requireNonNull(world, "world");
        requireFinite(x, "x");
        requireFinite(y, "y");
        requireFinite(z, "z");
        requireFinite(yaw, "yaw");
        requireFinite(pitch, "pitch");
    }

    public static Position of(WorldRef world, double x, double y, double z) {
        return new Position(world, x, y, z, 0f, 0f);
    }

    public Position atBlockCenter() {
        return new Position(world, blockX() + 0.5, y, blockZ() + 0.5, yaw, pitch);
    }

    public int blockX() {
        return (int) Math.floor(x);
    }

    public int blockY() {
        return (int) Math.floor(y);
    }

    public int blockZ() {
        return (int) Math.floor(z);
    }

    public boolean sameBlock(Position other) {
        Objects.requireNonNull(other, "other");
        return world.equals(other.world)
                && blockX() == other.blockX()
                && blockY() == other.blockY()
                && blockZ() == other.blockZ();
    }

    public double distanceTo(Position other) {
        Objects.requireNonNull(other, "other");
        if (!world.equals(other.world)) {
            return Double.POSITIVE_INFINITY;
        }
        double dx = x - other.x;
        double dy = y - other.y;
        double dz = z - other.z;
        return Math.sqrt((dx * dx) + (dy * dy) + (dz * dz));
    }

    private static void requireFinite(double value, String field) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException(field + " must be finite: " + value);
        }
    }

    private static void requireFinite(float value, String field) {
        if (!Float.isFinite(value)) {
            throw new IllegalArgumentException(field + " must be finite: " + value);
        }
    }
}
