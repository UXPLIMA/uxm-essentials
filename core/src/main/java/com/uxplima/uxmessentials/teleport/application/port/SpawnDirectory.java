package com.uxplima.uxmessentials.teleport.application.port;

import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.ServerScope;
import com.uxplima.uxmessentials.shared.domain.WorldRef;
import com.uxplima.uxmessentials.teleport.domain.SpawnMirror;
import org.jspecify.annotations.Nullable;

/**
 * Outbound port for spawn resolution: the operator-set per-world spawn, the main spawns used when a world has
 * no spawn of its own (one network-wide and one for each server scope an operator set), operator-defined named
 * spawns, and the per-world spawn-mirror rules. The
 * {@link com.uxplima.uxmessentials.teleport.application.ResolveSpawn} use case folds a mirror (when present)
 * through this directory so a mirrored {@code /spawn} reads the live target-world spawn rather than a copied
 * location.
 *
 * <p>Two read methods address the per-world spawn at different layers. {@link #operatorSpawn} returns only
 * the operator-set row (empty when none) so the use case can fall through to the {@link #mainSpawn} and then
 * the directory's own last-resort {@link #defaultSpawn}; {@link #defaultSpawn} is the bottom of the chain and
 * may fold in a platform fallback (the vanilla world spawn) so {@code /spawn} still answers on a fresh server.
 */
public interface SpawnDirectory {

    Optional<Position> defaultSpawn(WorldRef world);

    Optional<Position> operatorSpawn(WorldRef world);

    Optional<Position> mainSpawn(@Nullable ServerScope scope);

    Optional<Position> namedSpawn(String name);

    Optional<SpawnMirror> mirrorFor(WorldRef world);

    void setDefaultSpawn(WorldRef world, Position position);

    void setNamedSpawn(String name, Position position);

    void setMainSpawn(@Nullable ServerScope scope, Position position);

    boolean removeDefaultSpawn(WorldRef world);

    void setMirror(SpawnMirror mirror);
}
