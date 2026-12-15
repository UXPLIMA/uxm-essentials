package com.uxplima.uxmessentials.api.action;

import java.util.Optional;

public interface UxmActions {

    Optional<UxmEconomyActions> economy();

    Optional<UxmHomeActions> homes();

    Optional<UxmWarpActions> warps();

    Optional<UxmKitActions> kits();

    Optional<UxmModerationActions> moderation();

    Optional<UxmPlayerStateActions> playerState();

    Optional<UxmPresenceActions> presence();

    Optional<UxmVanishActions> vanish();

    Optional<UxmTeleportActions> teleport();

    Optional<UxmWorldsActions> worlds();

    Optional<UxmRanksActions> ranks();

    Optional<UxmInvRollbackActions> invRollback();

    Optional<UxmSecurityActions> security();

    Optional<UxmVoteActions> vote();

    Optional<UxmMessagingActions> messaging();

    Optional<UxmVaultsActions> vaults();

    Optional<UxmPlayerWarpsActions> playerWarps();

    Optional<UxmNpcActions> npc();

    Optional<UxmHologramsActions> holograms();

    Optional<UxmScoreboardActions> scoreboard();

    Optional<UxmBossBarActions> bossBar();

    Optional<UxmTablistActions> tablist();

    Optional<UxmNametagActions> nametags();
}
