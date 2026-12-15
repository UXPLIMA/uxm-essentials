package com.uxplima.uxmessentials.shared.adapter.outbound.papi;

import java.util.Objects;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.adapter.outbound.lookup.VisibleNetwork;
import com.uxplima.uxmessentials.shared.application.permission.SocialPermissions;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.staff.application.port.StaffModeStore;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class StaffStaffPlaceholders implements StaffPlaceholders {

    private static final String STAFF_MEMBER_NODE = SocialPermissions.STAFF_MEMBER;

    private final StaffModeStore store;
    private final Server server;
    private final VisibleNetwork network;

    public StaffStaffPlaceholders(StaffModeStore store, Server server, VisibleNetwork network) {
        this.store = Objects.requireNonNull(store, "store");
        this.server = Objects.requireNonNull(server, "server");
        this.network = Objects.requireNonNull(network, "network");
    }

    @Override
    public boolean inStaffMode(PlayerRef who) {
        return store.isActive(Objects.requireNonNull(who, "who"));
    }

    @Override
    public int onlineStaffCount() {
        int count = network.staffElsewhereCount();
        for (Player player : server.getOnlinePlayers()) {
            if (player.hasPermission(STAFF_MEMBER_NODE)) {
                count++;
            }
        }
        return count;
    }
}
