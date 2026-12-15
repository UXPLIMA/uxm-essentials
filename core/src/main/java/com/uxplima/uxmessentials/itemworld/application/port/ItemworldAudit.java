package com.uxplima.uxmessentials.itemworld.application.port;

import java.util.Optional;

import com.uxplima.uxmessentials.itemworld.domain.MobSpec;
import com.uxplima.uxmessentials.itemworld.domain.PurgeSelection;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface ItemworldAudit {

    void gave(PlayerRef actor, PlayerRef target, String itemKey, int amount);

    void spawnedMob(PlayerRef actor, MobSpec spec, int spawned);

    void retypedSpawner(PlayerRef actor, String mobType);

    void killed(PlayerRef actor, String target);

    void butchered(PlayerRef actor, PurgeSelection selection, int removed);

    void killedAll(PlayerRef actor, PurgeSelection selection, int removed);

    void removed(PlayerRef actor, PurgeSelection selection, int removed);

    void struckLightning(PlayerRef actor, Optional<PlayerRef> target);

    void launchedFireball(PlayerRef actor);

    void firedKittycannon(PlayerRef actor);

    void threwAntioch(PlayerRef actor);

    void firedBeezooka(PlayerRef actor);

    void brokeBlock(PlayerRef actor, String blockType);

    void grewTree(PlayerRef actor, String type);

    void nuked(PlayerRef actor, Optional<PlayerRef> target);
}
