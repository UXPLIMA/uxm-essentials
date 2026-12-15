package com.uxplima.uxmessentials.shared.adapter.inbound.ip;

import java.util.Objects;

import org.bukkit.plugin.PluginManager;

import com.uxplima.uxmessentials.shared.application.RelayAddresses;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class RelaySetup {

    private RelaySetup() {}

    public static void report(PluginManager plugins, RelayAddresses relays, Logger log) {
        Objects.requireNonNull(plugins, "plugins");
        Objects.requireNonNull(relays, "relays");
        Objects.requireNonNull(log, "log");
        if (plugins.isPluginEnabled("Geyser-Spigot") && !plugins.isPluginEnabled("floodgate")) {
            log.warn(
                    "event=relay_setup setup=geyser_without_floodgate relays_listed={} detail=Bedrock players may all"
                            + " arrive from Geyser's address. Loopback is treated as shared; list any other address Geyser"
                            + " connects from under relay-addresses in config.conf, or install Floodgate so each player keeps"
                            + " their own.",
                    relays.listed());
        } else if (relays.listed()) {
            log.info("event=relay_setup setup=listed detail=the listed relay-addresses are treated as shared");
        }
    }
}
