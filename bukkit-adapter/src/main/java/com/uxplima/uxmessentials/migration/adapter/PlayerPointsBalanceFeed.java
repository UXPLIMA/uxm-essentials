package com.uxplima.uxmessentials.migration.adapter;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.migration.convert.live.BalanceFeed;
import com.uxplima.uxmessentials.migration.convert.map.ImportedUser;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class PlayerPointsBalanceFeed implements BalanceFeed {

    private static final String PLUGIN_NAME = "PlayerPoints";
    private static final String API_CLASS = "org.black_ixx.playerpoints.PlayerPoints";

    private final Plugin plugin;
    private final FeedAccounts accounts;
    private final Logger log;

    PlayerPointsBalanceFeed(Plugin plugin, FeedAccounts accounts, Logger log) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.accounts = Objects.requireNonNull(accounts, "accounts");
        this.log = Objects.requireNonNull(log, "log");
    }

    @Override
    public boolean available() {
        return plugin.getServer().getPluginManager().isPluginEnabled(PLUGIN_NAME);
    }

    @Override
    public Stream<ImportedUser> users() {
        if (!available()) {
            return Stream.empty();
        }
        Lookup lookup;
        try {
            Object api = Class.forName(API_CLASS).getMethod("getAPI").invoke(null);
            Method look = api.getClass().getMethod("look", UUID.class);
            lookup = new Lookup(api, look);
        } catch (ReflectiveOperationException reflectionFailure) {
            log.warn("PlayerPoints import skipped: its API could not be reached: {}", reflectionFailure.toString());
            return Stream.empty();
        }
        return accounts.all().map(account -> toUser(account, lookup)).flatMap(Optional::stream);
    }

    private Optional<ImportedUser> toUser(FeedAccounts.Account account, Lookup lookup) {
        OfflinePlayer op = account.player();
        int points;
        try {
            points = (Integer) lookup.look().invoke(lookup.api(), op.getUniqueId());
        } catch (ReflectiveOperationException reflectionFailure) {
            log.warn("PlayerPoints lookup failed for {}: {}", op.getUniqueId(), reflectionFailure.toString());
            return Optional.empty();
        }
        if (points <= 0) {
            return Optional.empty();
        }
        PlayerRef owner = new PlayerRef(op.getUniqueId(), account.name());
        return Optional.of(new ImportedUser(owner, List.of(), Optional.of(BigDecimal.valueOf(points)), List.of()));
    }

    private record Lookup(Object api, Method look) {}
}
