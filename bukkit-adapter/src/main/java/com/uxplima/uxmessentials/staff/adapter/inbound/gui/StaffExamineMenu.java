package com.uxplima.uxmessentials.staff.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.staff.adapter.inbound.gui.StaffPlayerMenu.PlayerHeads;
import com.uxplima.uxmessentials.staff.application.port.StaffInspector;
import com.uxplima.uxmessentials.staff.domain.StaffMessageKey;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.spec.MenuSpecs;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class StaffExamineMenu {

    public static final String SPEC_ID = "staff-examine";

    private static final String SPEC_RESOURCE = "modules/staff/gui/staff-examine.conf";

    private final Menus menus;
    private final Server server;
    private final Messages messages;
    private final MessageSink sink;
    private final StaffInspector inspector;

    public StaffExamineMenu(Menus menus, Server server, Messages messages, MessageSink sink, StaffInspector inspector) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.server = Objects.requireNonNull(server, "server");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.sink = Objects.requireNonNull(sink, "sink");
        this.inspector = Objects.requireNonNull(inspector, "inspector");
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        bindings.action("staff:examine", this::examine);
        menus.registerSpec(SPEC_ID, MenuSpecs.loadOrBundled(SPEC_RESOURCE, dataFolder, 6, EngineLog.of(log)));
    }

    public void open(Player looker, List<PlayerRef> players) {
        Objects.requireNonNull(looker, "looker");
        Objects.requireNonNull(players, "players");
        menus.open(looker, SPEC_ID, new PlayerHeads(players));
    }

    private void examine(MenuActionContext ctx) {
        PlayerRef looker = BukkitRefs.toRef(ctx.viewer());
        UUID targetId = ctx.entry(PlayerRef.class).uuid();
        Player target = server.getPlayer(targetId);
        ctx.player().closeInventory();
        if (target == null) {
            return;
        }
        PlayerRef targetRef = new PlayerRef(target.getUniqueId(), target.getName());
        inspector.inspect(looker, targetRef);
        sink.deliver(looker, messages.resolve(looker, StaffMessageKey.STAFF_EXAMINE_INFO, info(target)));
    }

    private static Map<String, String> info(Player target) {
        return Map.of(
                "target", target.getName(),
                "ping", Integer.toString(target.getPing()),
                "gamemode", target.getGameMode().name(),
                "health", Integer.toString((int) Math.round(target.getHealth())),
                "world", target.getWorld().getName());
    }
}
