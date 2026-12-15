package com.uxplima.uxmessentials.migration.adapter;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import com.uxplima.uxmessentials.economy.application.port.WalletRepository;
import com.uxplima.uxmessentials.holograms.application.port.HologramRepository;
import com.uxplima.uxmessentials.holograms.application.port.HologramView;
import com.uxplima.uxmessentials.homes.application.port.HomeRepository;
import com.uxplima.uxmessentials.kits.application.LocalKitClaims;
import com.uxplima.uxmessentials.kits.application.port.KitRepository;
import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpRepository;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.warps.application.port.WarpRepository;
import com.uxplima.uxmessentials.worlds.application.port.WorldRepository;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class ImportTargets {

    private final Logger log;
    private @Nullable HomeRepository homes;
    private @Nullable WalletRepository wallets;
    private @Nullable WarpRepository warps;
    private @Nullable KitRepository kits;
    private @Nullable LocalKitClaims kitClaims;
    private @Nullable HologramRepository holograms;
    private @Nullable WorldRepository worlds;
    private @Nullable PlayerWarpRepository playerWarps;
    private volatile @Nullable Runnable mutesWritten;

    public ImportTargets(Logger log) {
        this.log = Objects.requireNonNull(log, "log");
    }

    public Runnable homes(HomeRepository live) {
        HomeRepository registered = Objects.requireNonNull(live, "live");
        this.homes = registered;
        return () -> {
            if (homes == registered) {
                homes = null;
            }
        };
    }

    public Runnable wallets(WalletRepository live) {
        WalletRepository registered = Objects.requireNonNull(live, "live");
        this.wallets = registered;
        return () -> {
            if (wallets == registered) {
                wallets = null;
            }
        };
    }

    public Runnable warps(WarpRepository live) {
        WarpRepository registered = Objects.requireNonNull(live, "live");
        this.warps = registered;
        return () -> {
            if (warps == registered) {
                warps = null;
            }
        };
    }

    public Runnable kits(KitRepository live) {
        KitRepository registered = Objects.requireNonNull(live, "live");
        this.kits = registered;
        return () -> {
            if (kits == registered) {
                kits = null;
            }
        };
    }

    public Runnable kitClaims(LocalKitClaims live) {
        LocalKitClaims registered = Objects.requireNonNull(live, "live");
        this.kitClaims = registered;
        return () -> {
            if (kitClaims == registered) {
                kitClaims = null;
            }
        };
    }

    public Runnable holograms(HologramRepository live, HologramView renderer) {
        HologramRepository registered = new RenderingHologramRepository(
                Objects.requireNonNull(live, "live"), Objects.requireNonNull(renderer, "renderer"), log);
        this.holograms = registered;
        return () -> {
            if (holograms == registered) {
                holograms = null;
            }
        };
    }

    public Runnable worlds(WorldRepository live) {
        WorldRepository registered = Objects.requireNonNull(live, "live");
        this.worlds = registered;
        return () -> {
            if (worlds == registered) {
                worlds = null;
            }
        };
    }

    public Runnable playerWarps(PlayerWarpRepository live) {
        PlayerWarpRepository registered = Objects.requireNonNull(live, "live");
        this.playerWarps = registered;
        return () -> {
            if (playerWarps == registered) {
                playerWarps = null;
            }
        };
    }

    public HomeRepository homesOr(Supplier<HomeRepository> store) {
        return orElse(homes, store);
    }

    public WalletRepository walletsOr(Supplier<WalletRepository> store) {
        return orElse(wallets, store);
    }

    public WarpRepository warpsOr(Supplier<WarpRepository> store) {
        return orElse(warps, store);
    }

    public KitRepository kitsOr(Supplier<KitRepository> store) {
        return orElse(kits, store);
    }

    public Optional<LocalKitClaims> kitClaims() {
        return Optional.ofNullable(kitClaims);
    }

    public HologramRepository hologramsOr(Supplier<HologramRepository> store) {
        return orElse(holograms, store);
    }

    public WorldRepository worldsOr(Supplier<WorldRepository> store) {
        return orElse(worlds, store);
    }

    public Runnable mutes(Runnable refresh) {
        Runnable registered = Objects.requireNonNull(refresh, "refresh");
        this.mutesWritten = registered;
        return () -> {
            if (mutesWritten == registered) {
                mutesWritten = null;
            }
        };
    }

    public void mutesImported() {
        Runnable refresh = mutesWritten;
        if (refresh != null) {
            refresh.run();
        }
    }

    public PlayerWarpRepository playerWarpsOr(Supplier<PlayerWarpRepository> store) {
        return orElse(playerWarps, store);
    }

    private static <T> T orElse(@Nullable T live, Supplier<T> store) {
        Objects.requireNonNull(store, "store");
        return live != null ? live : Objects.requireNonNull(store.get(), "store");
    }
}
