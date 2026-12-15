package com.uxplima.uxmessentials.teleport.application;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.WorldLookup;
import com.uxplima.uxmessentials.shared.domain.LocalServer;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.ServerScope;
import com.uxplima.uxmessentials.shared.domain.Unit;
import com.uxplima.uxmessentials.shared.domain.WorldRef;
import com.uxplima.uxmessentials.teleport.application.port.SpawnDirectory;
import com.uxplima.uxmessentials.teleport.domain.Destination;
import com.uxplima.uxmessentials.teleport.domain.SpawnMirror;
import com.uxplima.uxmessentials.teleport.domain.TeleportError;
import com.uxplima.uxmessentials.teleport.domain.TeleportKind;
import com.uxplima.uxmessentials.teleport.domain.TeleportMessageKey;
import org.jspecify.annotations.Nullable;

public final class ResolveSpawn {

    public static final String NETWORK = "network";

    private final SpawnDirectory spawns;
    private final WorldLookup worlds;
    private final TeleportEngine engine;
    private final Notifier notifier;
    private final LocalServer local;
    private final @Nullable ServerScope defaultMainScope;

    public ResolveSpawn(
            SpawnDirectory spawns,
            WorldLookup worlds,
            TeleportEngine engine,
            Notifier notifier,
            LocalServer local,
            @Nullable ServerScope defaultMainScope) {
        this.spawns = Objects.requireNonNull(spawns, "spawns");
        this.worlds = Objects.requireNonNull(worlds, "worlds");
        this.engine = Objects.requireNonNull(engine, "engine");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.local = Objects.requireNonNull(local, "local");
        this.defaultMainScope = defaultMainScope;
    }

    public Result<Unit, TeleportError> toDefaultSpawn(PlayerRef who, WorldRef currentWorld) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(currentWorld, "currentWorld");
        Optional<Position> spawn = resolveDefault(currentWorld);
        return go(who, spawn);
    }

    public Result<Unit, TeleportError> toNamedSpawn(PlayerRef who, String name) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(name, "name");
        return go(who, spawns.namedSpawn(name));
    }

    public void setDefaultSpawn(WorldRef world, Position position) {
        spawns.setDefaultSpawn(Objects.requireNonNull(world, "world"), Objects.requireNonNull(position, "position"));
    }

    public void setNamedSpawn(String name, Position position) {
        spawns.setNamedSpawn(Objects.requireNonNull(name, "name"), Objects.requireNonNull(position, "position"));
    }

    public void setMain(PlayerRef who, Position position) {
        writeMain(who, defaultMainScope, position);
    }

    public boolean setMain(PlayerRef who, String written, Position position) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(written, "written");
        Objects.requireNonNull(position, "position");
        if (written.strip().equalsIgnoreCase(NETWORK)) {
            writeMain(who, null, position);
            return true;
        }
        Optional<ServerScope> scope = local.parse(written);
        if (scope.isEmpty()) {
            notifier.send(who, TeleportMessageKey.SPAWN_SCOPE_INVALID, Map.of("scope", written));
            return false;
        }
        writeMain(who, scope.get(), position);
        return true;
    }

    private void writeMain(PlayerRef who, @Nullable ServerScope scope, Position position) {
        Objects.requireNonNull(who, "who");
        spawns.setMainSpawn(scope, Objects.requireNonNull(position, "position"));
        if (scope == null) {
            notifier.send(who, TeleportMessageKey.SPAWN_MAIN_SET);
        } else {
            notifier.send(who, TeleportMessageKey.SPAWN_MAIN_SET_SCOPED, Map.of("scope", scope.value()));
        }
    }

    public List<String> scopeSuggestions() {
        List<String> words = new ArrayList<>();
        words.add(NETWORK);
        words.addAll(local.suggestions());
        return List.copyOf(words);
    }

    public Optional<Position> resolveMain() {
        return mainFor(spawns, local);
    }

    public static Optional<Position> mainFor(SpawnDirectory spawns, LocalServer local) {
        for (ServerScope scope : local.loadedScopes()) {
            Optional<Position> scoped = spawns.mainSpawn(scope);
            if (scoped.isPresent()) {
                return scoped;
            }
        }
        return spawns.mainSpawn(null);
    }

    public void removeWorldSpawn(PlayerRef who, WorldRef world) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(world, "world");
        boolean removed = spawns.removeDefaultSpawn(world);
        notifier.send(who, removed ? TeleportMessageKey.SPAWN_REMOVED : TeleportMessageKey.SPAWN_REMOVE_NONE);
    }

    public void mirror(PlayerRef who, WorldRef currentWorld, String targetWorldName) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(currentWorld, "currentWorld");
        Objects.requireNonNull(targetWorldName, "targetWorldName");
        Optional<WorldRef> target = worlds.findByName(targetWorldName);
        if (target.isEmpty()) {
            notifier.send(who, TeleportMessageKey.SPAWN_MIRROR_UNKNOWN_WORLD, Map.of("world", targetWorldName));
            return;
        }
        if (target.get().uid().equals(currentWorld.uid())) {
            notifier.send(who, TeleportMessageKey.SPAWN_MIRROR_SELF);
            return;
        }
        spawns.setMirror(new SpawnMirror(currentWorld.uid(), target.get().uid()));
        notifier.send(
                who,
                TeleportMessageKey.SPAWN_MIRRORED,
                Map.of("world", target.get().name()));
    }

    public Optional<Position> resolveDefault(WorldRef world) {
        Objects.requireNonNull(world, "world");
        WorldRef effective = spawns.mirrorFor(world).flatMap(this::targetWorld).orElse(world);
        return spawns.operatorSpawn(effective).or(this::resolveMain).or(() -> spawns.defaultSpawn(effective));
    }

    private Result<Unit, TeleportError> go(PlayerRef who, Optional<Position> spawn) {
        if (spawn.isEmpty()) {
            notifier.send(who, TeleportMessageKey.SPAWN_UNRESOLVED);
            return Result.err(TeleportError.SPAWN_UNRESOLVED);
        }
        return engine.launch(who, Destination.at(spawn.get()), TeleportKind.SPAWN, ended -> {
            if (ended.landed()) {
                notifier.send(who, TeleportMessageKey.SPAWN_TELEPORTED);
            }
        });
    }

    private Optional<WorldRef> targetWorld(SpawnMirror mirror) {
        UUID target = mirror.targetWorld();
        return worlds.findByUid(target);
    }
}
