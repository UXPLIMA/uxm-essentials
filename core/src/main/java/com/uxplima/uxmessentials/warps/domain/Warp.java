package com.uxplima.uxmessentials.warps.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.OwnCooldown;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;

public record Warp(
        WarpName name,
        Position location,
        PlayerRef owner,
        Instant createdAt,
        WarpCost cost,
        Optional<String> requiredPermission,
        long visitors,
        Optional<String> password,
        boolean isLocked,
        java.util.List<WelcomeMessage> welcomeMessages,
        Optional<String> departureSound,
        Optional<String> arrivalSound,
        Optional<String> departureParticle,
        Optional<String> arrivalParticle,
        Optional<Double> warmupOverrideSeconds,
        Optional<Double> cooldownOverrideSeconds,
        Optional<String> iconMaterial,
        Optional<String> categoryId,
        Optional<String> server) {

    public static final String UNSCOPED = "unscoped";

    public Warp {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(location, "location");
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(cost, "cost");
        Objects.requireNonNull(requiredPermission, "requiredPermission");
        Objects.requireNonNull(password, "password");
        Objects.requireNonNull(welcomeMessages, "welcomeMessages");
        Objects.requireNonNull(departureSound, "departureSound");
        Objects.requireNonNull(arrivalSound, "arrivalSound");
        Objects.requireNonNull(departureParticle, "departureParticle");
        Objects.requireNonNull(arrivalParticle, "arrivalParticle");
        Objects.requireNonNull(warmupOverrideSeconds, "warmupOverrideSeconds");
        Objects.requireNonNull(cooldownOverrideSeconds, "cooldownOverrideSeconds");
        Objects.requireNonNull(iconMaterial, "iconMaterial");
        Objects.requireNonNull(categoryId, "categoryId");
        Objects.requireNonNull(server, "server");
        if (server.filter(String::isBlank).isPresent()) {
            throw new IllegalArgumentException("a warp's server must not be blank");
        }
    }

    public Warp(
            WarpName name,
            Position location,
            PlayerRef owner,
            Instant createdAt,
            WarpCost cost,
            Optional<String> requiredPermission) {
        this(
                name,
                location,
                owner,
                createdAt,
                cost,
                requiredPermission,
                0L,
                Optional.empty(),
                false,
                java.util.List.of(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty());
    }

    public Warp(
            WarpName name,
            Position location,
            PlayerRef owner,
            Instant createdAt,
            WarpCost cost,
            Optional<String> requiredPermission,
            long visitors,
            Optional<String> password,
            boolean isLocked) {
        this(
                name,
                location,
                owner,
                createdAt,
                cost,
                requiredPermission,
                visitors,
                password,
                isLocked,
                java.util.List.of(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty());
    }

    public static Warp create(WarpName name, Position location, PlayerRef owner, Instant createdAt) {
        return new Warp(
                name,
                location,
                owner,
                createdAt,
                WarpCost.free(),
                Optional.empty(),
                0L,
                Optional.empty(),
                false,
                java.util.List.of(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty());
    }

    public static Warp create(
            WarpName name,
            Position location,
            PlayerRef owner,
            Instant createdAt,
            WarpCost cost,
            Optional<String> requiredPermission) {
        return new Warp(
                name,
                location,
                owner,
                createdAt,
                cost,
                normalisePermission(requiredPermission),
                0L,
                Optional.empty(),
                false,
                java.util.List.of(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty());
    }

    WarpBuilder toBuilder() {
        return new WarpBuilder(this);
    }

    public Warp movedTo(Position newLocation, Optional<String> onServer) {
        Objects.requireNonNull(onServer, "onServer");
        return toBuilder()
                .location(Objects.requireNonNull(newLocation, "newLocation"))
                .server(Optional.of(onServer.orElse(UNSCOPED)))
                .build();
    }

    public Warp onServer(String onServer) {
        return toBuilder()
                .server(Optional.of(Objects.requireNonNull(onServer, "onServer")))
                .build();
    }

    public Optional<OwnCooldown> ownCooldown() {
        return cooldownOverrideSeconds.map(
                seconds -> new OwnCooldown("warp." + name.value(), Duration.ofMillis((long) (seconds * 1000))));
    }

    public boolean livesElsewhere(String localServer) {
        Objects.requireNonNull(localServer, "localServer");
        return knownServer().filter(name -> !name.equals(localServer)).isPresent();
    }

    public Optional<String> knownServer() {
        return server.filter(name -> !name.equals(UNSCOPED));
    }

    public Warp withCost(WarpCost newCost) {
        return toBuilder().cost(Objects.requireNonNull(newCost, "newCost")).build();
    }

    public Warp incrementedVisitors() {
        return toBuilder().visitors(visitors + 1).build();
    }

    public Warp withPassword(Optional<String> newPassword) {
        return toBuilder().password(normalisePermission(newPassword)).build();
    }

    public Warp withLocked(boolean locked) {
        return toBuilder().isLocked(locked).build();
    }

    public Warp withWelcomeMessages(java.util.List<WelcomeMessage> messages) {
        return toBuilder().welcomeMessages(Objects.requireNonNull(messages)).build();
    }

    public Warp withDepartureSound(Optional<String> sound) {
        return toBuilder().departureSound(sound).build();
    }

    public Warp withArrivalSound(Optional<String> sound) {
        return toBuilder().arrivalSound(sound).build();
    }

    public Warp withDepartureParticle(Optional<String> particle) {
        return toBuilder().departureParticle(particle).build();
    }

    public Warp withArrivalParticle(Optional<String> particle) {
        return toBuilder().arrivalParticle(particle).build();
    }

    public Warp withWarmupOverride(Optional<Double> seconds) {
        return toBuilder().warmupOverrideSeconds(seconds).build();
    }

    public Warp withCooldownOverride(Optional<Double> seconds) {
        return toBuilder().cooldownOverrideSeconds(seconds).build();
    }

    public Warp withIconMaterial(Optional<String> material) {
        return toBuilder().iconMaterial(material).build();
    }

    public Warp withCategoryId(Optional<String> categoryId) {
        return toBuilder()
                .categoryId(Objects.requireNonNull(categoryId, "categoryId"))
                .build();
    }

    public boolean hasCost() {
        return !cost.isFree();
    }

    private static Optional<String> normalisePermission(Optional<String> permission) {
        Objects.requireNonNull(permission, "requiredPermission");
        return permission.map(String::strip).filter(node -> !node.isEmpty());
    }
}
