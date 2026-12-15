package com.uxplima.uxmessentials.itemworld.adapter;

import java.util.Objects;

import com.uxplima.uxmessentials.itemworld.adapter.outbound.OfflineContainers;
import com.uxplima.uxmessentials.itemworld.application.ItemworldConfig;
import com.uxplima.uxmessentials.itemworld.application.port.ItemworldAudit;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.NetworkTargets;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiLayout;
import com.uxplima.uxmessentials.shared.adapter.outbound.skin.HeadTextures;
import com.uxplima.uxmessentials.shared.application.module.KernelPorts;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record ItemworldServices(
        KernelPorts kernel,
        ItemworldAudit audit,
        ItemworldConfig config,
        GuiLayout disposalLayout,
        HeadTextures heads,
        NetworkTargets targets,
        OfflineContainers offline) {

    public ItemworldServices {
        Objects.requireNonNull(kernel, "kernel");
        Objects.requireNonNull(audit, "audit");
        Objects.requireNonNull(config, "config");
        Objects.requireNonNull(disposalLayout, "disposalLayout");
        Objects.requireNonNull(heads, "heads");
        Objects.requireNonNull(targets, "targets");
        Objects.requireNonNull(offline, "offline");
    }
}
