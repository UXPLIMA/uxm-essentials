package com.uxplima.uxmessentials.holograms.domain;

import java.util.Objects;

import org.jspecify.annotations.Nullable;

public record Visibility(Mode mode, @Nullable String permission, int distance) {

    public static final int UNLIMITED = 0;

    public static final int MAX_DISTANCE = 256;

    public enum Mode {
        ALL,
        PERMISSION,
        MANUAL
    }

    public Visibility {
        Objects.requireNonNull(mode, "mode");
        if (mode == Mode.PERMISSION && (permission == null || permission.isBlank())) {
            throw new IllegalArgumentException("PERMISSION visibility needs a non-blank permission node");
        }
        if (mode != Mode.PERMISSION && permission != null) {
            throw new IllegalArgumentException(mode + " visibility carries no permission node");
        }
        if (distance < 0) {
            throw new IllegalArgumentException("distance must not be negative: " + distance);
        }
    }

    public static Visibility everyone() {
        return new Visibility(Mode.ALL, null, UNLIMITED);
    }

    public static Visibility restrictedTo(String node) {
        return new Visibility(Mode.PERMISSION, requireNode(node), UNLIMITED);
    }

    public static Visibility manual() {
        return new Visibility(Mode.MANUAL, null, UNLIMITED);
    }

    public Visibility toEveryone() {
        return new Visibility(Mode.ALL, null, distance);
    }

    public Visibility toPermission(String node) {
        return new Visibility(Mode.PERMISSION, requireNode(node), distance);
    }

    public Visibility toManual() {
        return new Visibility(Mode.MANUAL, null, distance);
    }

    public Visibility withDistance(int blocks) {
        return new Visibility(mode, permission, blocks);
    }

    public static int clampDistance(int raw) {
        return Math.min(MAX_DISTANCE, Math.max(UNLIMITED, raw));
    }

    public boolean isPermissionGated() {
        return mode == Mode.PERMISSION;
    }

    public boolean isManual() {
        return mode == Mode.MANUAL;
    }

    public boolean hasDistanceLimit() {
        return distance > UNLIMITED;
    }

    private static String requireNode(String node) {
        Objects.requireNonNull(node, "node");
        if (node.isBlank()) {
            throw new IllegalArgumentException("permission node must be non-blank");
        }
        return node;
    }
}
