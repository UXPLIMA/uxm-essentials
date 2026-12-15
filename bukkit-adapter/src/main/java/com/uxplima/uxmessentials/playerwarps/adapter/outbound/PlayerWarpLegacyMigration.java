package com.uxplima.uxmessentials.playerwarps.adapter.outbound;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.persistence.playerwarps.PlayerWarpDataMigration;
import com.uxplima.uxmessentials.persistence.playerwarps.PlayerWarpRenameNotice;
import com.uxplima.uxmessentials.persistence.playerwarps.PlayerWarpServerClaimer;
import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.shared.application.module.KernelPorts;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PlayerWarpLegacyMigration {

    private final Plugin plugin;
    private final Persistence persistence;
    private final KernelPorts kernel;
    private final Optional<String> serverId;

    public PlayerWarpLegacyMigration(
            Plugin plugin, Persistence persistence, KernelPorts kernel, Optional<String> serverId) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.persistence = Objects.requireNonNull(persistence, "persistence");
        this.kernel = Objects.requireNonNull(kernel, "kernel");
        this.serverId = Objects.requireNonNull(serverId, "serverId");
    }

    public void run() {
        Consumer<PlayerWarpRenameNotice> onRename = notice -> kernel.log()
                .info(
                        "event=playerwarp_renamed owner={} from={} to={}",
                        notice.owner(),
                        notice.oldName(),
                        notice.newName());
        kernel.scheduler().onGlobal(() -> {
            List<String> localWorldUids = plugin.getServer().getWorlds().stream()
                    .map(world -> world.getUID().toString())
                    .toList();
            kernel.scheduler().async(() -> {
                PlayerWarpDataMigration.run(persistence, onRename, kernel.log());
                claimServerId(localWorldUids);
            });
        });
    }

    private void claimServerId(List<String> localWorldUids) {
        if (serverId.isEmpty()) {
            return;
        }
        String server = serverId.get();
        int claimed = PlayerWarpServerClaimer.claim(persistence, server, localWorldUids);
        if (claimed > 0) {
            kernel.log().info("event=playerwarp_server_claim server={} claimed={}", server, claimed);
        }
    }
}
