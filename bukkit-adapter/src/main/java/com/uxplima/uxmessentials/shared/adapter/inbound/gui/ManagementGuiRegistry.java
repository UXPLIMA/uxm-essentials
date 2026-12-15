package com.uxplima.uxmessentials.shared.adapter.inbound.gui;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.port.Permissions;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ManagementGuiRegistry {

    private final Map<String, ManagementGuiEntry> entries = new LinkedHashMap<>();
    private final HubTrail trail = new HubTrail();

    public HubTrail trail() {
        return trail;
    }

    public void register(ManagementGuiEntry entry) {
        Objects.requireNonNull(entry, "entry");
        entries.put(entry.id(), entry);
    }

    public List<ManagementGuiEntry> entries() {
        return List.copyOf(entries.values());
    }

    public List<ManagementGuiEntry> entriesFor(PlayerRef viewer, Permissions permissions) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(permissions, "permissions");
        List<ManagementGuiEntry> permitted = new ArrayList<>();
        for (ManagementGuiEntry entry : entries.values()) {
            if (permissions.has(viewer, entry.permission())) {
                permitted.add(entry);
            }
        }
        return List.copyOf(permitted);
    }
}
