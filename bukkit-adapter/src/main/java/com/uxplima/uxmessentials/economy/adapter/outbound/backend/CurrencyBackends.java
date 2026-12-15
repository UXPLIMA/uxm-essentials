package com.uxplima.uxmessentials.economy.adapter.outbound.backend;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.bukkit.Server;

import com.uxplima.uxmessentials.economy.application.NativeCurrencyBackend;
import com.uxplima.uxmessentials.economy.application.SerialisingCurrencyBackend;
import com.uxplima.uxmessentials.economy.application.port.CurrencyBackend;
import com.uxplima.uxmessentials.economy.application.port.CurrencyBackendRegistry;
import com.uxplima.uxmessentials.economy.application.port.WalletRepository;
import com.uxplima.uxmessentials.shared.application.port.ConfigStore;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmlib.hook.Integrations;

public final class CurrencyBackends {

    private CurrencyBackends() {}

    public static CurrencyBackendRegistry discover(
            Server server,
            Integrations hooks,
            Logger log,
            Scheduler scheduler,
            WalletRepository wallets,
            ConfigStore config) {
        Objects.requireNonNull(server, "server");
        Objects.requireNonNull(hooks, "hooks");
        Objects.requireNonNull(log, "log");
        Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(wallets, "wallets");
        Objects.requireNonNull(config, "config");

        List<CurrencyBackend> backends = new ArrayList<>();
        backends.add(new NativeCurrencyBackend(wallets));
        backends.add(wrap(new ExpCurrencyBackend(server, scheduler, log)));
        if (present(server, "Vault")) {
            backends.add(wrap(new VaultCurrencyBackend(hooks)));
        }
        if (present(server, "PlayerPoints")) {
            backends.add(wrap(new PlayerPointsCurrencyBackend(server, log)));
        }
        for (String name : config.getKeys("backends.coinsengine")) {
            if (present(server, "CoinsEngine")) {
                backends.add(wrap(new CoinsEngineCurrencyBackend(name, server, log)));
            }
        }
        for (String name : config.getKeys("backends.zessentials")) {
            if (present(server, "zEssentials")) {
                backends.add(wrap(new ZEssentialsCurrencyBackend(name, server, log)));
            }
        }
        for (String name : config.getKeys("backends.placeholder")) {
            backends.add(wrap(PlaceholderCurrencyBackend.fromConfig(name, config, server, log, scheduler)));
        }
        backends.forEach(backend -> log.info("event=currency_backend_available id={}", backend.id()));
        return CurrencyBackendRegistry.of(backends);
    }

    private static CurrencyBackend wrap(CurrencyBackend backend) {
        return SerialisingCurrencyBackend.wrapIfNeeded(backend);
    }

    private static boolean present(Server server, String plugin) {
        var found = server.getPluginManager().getPlugin(plugin);
        return found != null && found.isEnabled();
    }
}
