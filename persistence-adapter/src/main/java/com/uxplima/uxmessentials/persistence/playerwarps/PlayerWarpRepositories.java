package com.uxplima.uxmessentials.persistence.playerwarps;

import java.time.Clock;
import java.util.Objects;

import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpPasswordStore;
import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpRepository;
import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpShuffle;
import com.uxplima.uxmessentials.playerwarps.application.port.WarpBanStore;
import com.uxplima.uxmessentials.playerwarps.application.port.WarpFavouriteStore;
import com.uxplima.uxmessentials.playerwarps.application.port.WarpMemberStore;
import com.uxplima.uxmessentials.playerwarps.application.port.WarpRatingRewardStore;
import com.uxplima.uxmessentials.playerwarps.application.port.WarpRatingStore;
import com.uxplima.uxmessentials.playerwarps.application.port.WarpWhitelistStore;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PlayerWarpRepositories {

    private PlayerWarpRepositories() {}

    public static PlayerWarpRepository cached(Persistence persistence) {
        return cached(persistence, java.util.UUID::toString);
    }

    public static PlayerWarpRepository cached(
            Persistence persistence, java.util.function.Function<java.util.UUID, String> names) {
        return cachedConcrete(persistence, names);
    }

    public static CachedPlayerWarpRepository cachedConcrete(
            Persistence persistence, java.util.function.Function<java.util.UUID, String> names) {
        Objects.requireNonNull(persistence, "persistence");
        Objects.requireNonNull(names, "names");
        return new CachedPlayerWarpRepository(new JooqPlayerWarpRepository(persistence.dsl(), names));
    }

    public static com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpBrowse browse(
            Persistence persistence, Clock clock, java.util.function.Function<java.util.UUID, String> names) {
        Objects.requireNonNull(persistence, "persistence");
        Objects.requireNonNull(clock, "clock");
        Objects.requireNonNull(names, "names");
        return new JooqPlayerWarpBrowse(persistence.dsl(), clock, names);
    }

    public static PlayerWarpShuffle shuffle(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new JooqPlayerWarpShuffle(persistence.dsl());
    }

    public static WarpBanStore banStore(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new JooqWarpBanStore(persistence.dsl());
    }

    public static WarpMemberStore memberStore(Persistence persistence, Logger log) {
        Objects.requireNonNull(persistence, "persistence");
        Objects.requireNonNull(log, "log");
        return new JooqWarpMemberStore(persistence.dsl(), log);
    }

    public static WarpWhitelistStore whitelistStore(Persistence persistence, Clock clock) {
        Objects.requireNonNull(persistence, "persistence");
        Objects.requireNonNull(clock, "clock");
        return new JooqWarpWhitelistStore(persistence.dsl(), clock);
    }

    public static WarpRatingStore ratingStore(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new JooqWarpRatingStore(persistence.dsl());
    }

    public static WarpRatingRewardStore ratingRewardStore(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new JooqWarpRatingRewardStore(persistence.dsl());
    }

    public static WarpFavouriteStore favouriteStore(Persistence persistence, Clock clock) {
        Objects.requireNonNull(persistence, "persistence");
        Objects.requireNonNull(clock, "clock");
        return new JooqWarpFavouriteStore(persistence.dsl(), clock);
    }

    public static PlayerWarpPasswordStore passwordStore(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new JooqPlayerWarpPasswordStore(persistence.dsl(), new Pbkdf2PasswordHasher());
    }
}
