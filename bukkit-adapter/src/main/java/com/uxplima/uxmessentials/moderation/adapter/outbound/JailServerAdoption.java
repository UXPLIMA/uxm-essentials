package com.uxplima.uxmessentials.moderation.adapter.outbound;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.Bukkit;
import org.bukkit.World;

import com.uxplima.uxmessentials.persistence.moderation.JailServerClaimer;
import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.shared.application.module.KernelPorts;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class JailServerAdoption implements Runnable {

    private final Persistence persistence;
    private final KernelPorts kernel;
    private final Optional<String> server;

    public JailServerAdoption(Persistence persistence, KernelPorts kernel, Optional<String> server) {
        this.persistence = Objects.requireNonNull(persistence, "persistence");
        this.kernel = Objects.requireNonNull(kernel, "kernel");
        this.server = Objects.requireNonNull(server, "server");
    }

    @Override
    public void run() {
        if (server.isEmpty()) {
            return;
        }
        String name = server.get();
        if (name.isBlank() || name.equals(JailServerClaimer.UNSCOPED)) {
            kernel.log()
                    .warn(
                            "event=jail_server_claim_skipped reason=reserved_server_name server={} fix=set a unique"
                                    + " network.server-name in config.conf",
                            name);
            return;
        }
        kernel.scheduler().onGlobal(() -> {
            List<String> localWorlds = Bukkit.getWorlds().stream()
                    .map(World::getUID)
                    .map(Object::toString)
                    .toList();
            kernel.scheduler().async(() -> claim(name, localWorlds));
        });
    }

    private void warnAboutForeign(String server, List<String> localWorlds) {
        List<String> foreign = JailServerClaimer.foreign(persistence, server, localWorlds);
        if (!foreign.isEmpty()) {
            kernel.log()
                    .warn(
                            "event=jail_server_mismatch server={} jails={} reason=world loaded here but jail names"
                                    + " another server impact=players jailed there may not reach the cell until this"
                                    + " is fixed fix=run /setjail <jail> on the server that should hold it",
                            server,
                            String.join(",", foreign));
        }
    }

    private void claim(String server, List<String> localWorlds) {
        try {
            List<String> claimed = JailServerClaimer.claim(persistence, server, localWorlds);
            warnAboutForeign(server, localWorlds);
            if (claimed.isEmpty()) {
                return;
            }
            kernel.log()
                    .info(
                            "event=jail_server_claim server={} claimed={} jails={} fix=/setjail <jail> on the server"
                                    + " that should hold one",
                            server,
                            claimed.size(),
                            String.join(",", claimed));
        } catch (RuntimeException unclaimed) {
            kernel.log().error("event=jail_server_claim_failed server=" + server, unclaimed);
        }
    }
}
