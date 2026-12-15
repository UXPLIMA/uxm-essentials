package com.uxplima.uxmessentials.api.bukkit;

import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

import org.bukkit.command.CommandSender;
import org.bukkit.plugin.Plugin;

import net.kyori.adventure.text.Component;

import com.uxplima.uxmessentials.api.action.UxmActions;
import com.uxplima.uxmessentials.api.bukkit.menu.MenuApi;
import com.uxplima.uxmessentials.api.query.UxmBossBarQuery;
import com.uxplima.uxmessentials.api.query.UxmCommandControlQuery;
import com.uxplima.uxmessentials.api.query.UxmEconomyQuery;
import com.uxplima.uxmessentials.api.query.UxmHologramsQuery;
import com.uxplima.uxmessentials.api.query.UxmHomesQuery;
import com.uxplima.uxmessentials.api.query.UxmInvRollbackQuery;
import com.uxplima.uxmessentials.api.query.UxmItemworldQuery;
import com.uxplima.uxmessentials.api.query.UxmKitsQuery;
import com.uxplima.uxmessentials.api.query.UxmMessagingQuery;
import com.uxplima.uxmessentials.api.query.UxmModerationQuery;
import com.uxplima.uxmessentials.api.query.UxmNpcQuery;
import com.uxplima.uxmessentials.api.query.UxmPlayerStateQuery;
import com.uxplima.uxmessentials.api.query.UxmPlayerWarpsQuery;
import com.uxplima.uxmessentials.api.query.UxmPlayersQuery;
import com.uxplima.uxmessentials.api.query.UxmPlaytimeQuery;
import com.uxplima.uxmessentials.api.query.UxmPresenceQuery;
import com.uxplima.uxmessentials.api.query.UxmRanksQuery;
import com.uxplima.uxmessentials.api.query.UxmRegionsQuery;
import com.uxplima.uxmessentials.api.query.UxmScoreboardQuery;
import com.uxplima.uxmessentials.api.query.UxmSecurityQuery;
import com.uxplima.uxmessentials.api.query.UxmSkinQuery;
import com.uxplima.uxmessentials.api.query.UxmStaffQuery;
import com.uxplima.uxmessentials.api.query.UxmTeleportQuery;
import com.uxplima.uxmessentials.api.query.UxmTradeQuery;
import com.uxplima.uxmessentials.api.query.UxmVanishQuery;
import com.uxplima.uxmessentials.api.query.UxmVaultsQuery;
import com.uxplima.uxmessentials.api.query.UxmVoteQuery;
import com.uxplima.uxmessentials.api.query.UxmWarpsQuery;
import com.uxplima.uxmessentials.api.query.UxmWorldsQuery;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public interface UxmEssentialsApi {

    String version();

    boolean isModuleEnabled(String moduleId);

    MenuApi menus();

    default Component message(CommandSender viewer, String key, Map<String, String> placeholders) {
        return Component.text(key);
    }

    UxmActions actions(Plugin plugin);

    UxmActions actions(Plugin plugin, String actingFor);

    default UxmPlayersQuery players() {
        throw new UnsupportedOperationException("this implementation of the API cannot look players up by name");
    }

    Optional<UxmHomesQuery> homes();

    Optional<UxmWarpsQuery> warps();

    Optional<UxmPlayerWarpsQuery> playerWarps();

    Optional<UxmEconomyQuery> economy();

    Optional<UxmKitsQuery> kits();

    Optional<UxmVaultsQuery> vaults();

    Optional<UxmModerationQuery> moderation();

    Optional<UxmPresenceQuery> presence();

    Optional<UxmVanishQuery> vanish();

    Optional<UxmPlaytimeQuery> playtime();

    Optional<UxmPlayerStateQuery> playerState();

    Optional<UxmWorldsQuery> worlds();

    Optional<UxmTeleportQuery> teleport();

    Optional<UxmRanksQuery> ranks();

    Optional<UxmTradeQuery> trade();

    Optional<UxmRegionsQuery> regions();

    default Optional<com.uxplima.uxmessentials.api.query.UxmGuardQuery> guard() {
        return Optional.empty();
    }

    Optional<UxmInvRollbackQuery> invRollback();

    Optional<UxmSkinQuery> skin();

    Optional<UxmSecurityQuery> security();

    Optional<UxmVoteQuery> vote();

    Optional<UxmMessagingQuery> messaging();

    Optional<UxmNpcQuery> npc();

    Optional<UxmHologramsQuery> holograms();

    Optional<UxmStaffQuery> staff();

    Optional<UxmItemworldQuery> itemworld();

    Optional<UxmCommandControlQuery> commandControl();

    Optional<UxmScoreboardQuery> scoreboard();

    Optional<UxmBossBarQuery> bossBar();

    static @Nullable UxmEssentialsApi get() {
        return UxmApiHolder.current();
    }

    static void whenReady(Consumer<UxmEssentialsApi> consumer) {
        UxmApiHolder.whenReady(consumer);
    }
}
