package com.uxplima.uxmessentials.staff.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmessentials.staff.application.port.StaffTeleport;
import com.uxplima.uxmessentials.staff.domain.StaffMessageKey;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.spec.MenuSpecs;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class StaffPlayerMenu {

    public static final String NAVIGATOR_SPEC_ID = "staff-navigator";

    public static final String LIST_SPEC_ID = "staff-list";

    private static final String NAVIGATOR_RESOURCE = "modules/staff/gui/staff-navigator.conf";
    private static final String LIST_RESOURCE = "modules/staff/gui/staff-list.conf";

    private final Menus menus;
    private final Server server;
    private final Messages messages;
    private final MessageSink sink;
    private final StaffTeleport teleport;

    public StaffPlayerMenu(Menus menus, Server server, Messages messages, MessageSink sink, StaffTeleport teleport) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.server = Objects.requireNonNull(server, "server");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.sink = Objects.requireNonNull(sink, "sink");
        this.teleport = Objects.requireNonNull(teleport, "teleport");
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        bindings.list("staff:players", ctx -> ctx.subject(PlayerHeads.class).players());
        MenuText.text(
                bindings, "staff_player_name", ctx -> ctx.entry(PlayerRef.class).name());
        bindings.action("staff:teleport-to", this::teleportTo);
        menus.registerSpec(
                NAVIGATOR_SPEC_ID, MenuSpecs.loadOrBundled(NAVIGATOR_RESOURCE, dataFolder, 6, EngineLog.of(log)));
        menus.registerSpec(LIST_SPEC_ID, MenuSpecs.loadOrBundled(LIST_RESOURCE, dataFolder, 6, EngineLog.of(log)));
    }

    public void openNavigator(Player looker, List<PlayerRef> players) {
        open(NAVIGATOR_SPEC_ID, looker, players);
    }

    public void openList(Player looker, List<PlayerRef> players) {
        open(LIST_SPEC_ID, looker, players);
    }

    private void open(String specId, Player looker, List<PlayerRef> players) {
        Objects.requireNonNull(looker, "looker");
        Objects.requireNonNull(players, "players");
        menus.open(looker, specId, new PlayerHeads(players));
    }

    private void teleportTo(MenuActionContext ctx) {
        PlayerRef looker = BukkitRefs.toRef(ctx.viewer());
        PlayerRef clicked = ctx.entry(PlayerRef.class);
        UUID targetId = clicked.uuid();
        ctx.player().closeInventory();
        Player target = server.getPlayer(targetId);
        if (target == null) {
            if (!teleport.teleportElsewhere(looker, clicked.name())) {
                deliver(looker, StaffMessageKey.STAFF_TELEPORT_FAILED, Map.of());
            }
            return;
        }
        String name = target.getName();
        var unused = teleport.teleportTo(looker, new PlayerRef(target.getUniqueId(), name))
                .thenAccept(ok -> deliver(
                        looker,
                        ok ? StaffMessageKey.STAFF_TELEPORTED : StaffMessageKey.STAFF_TELEPORT_FAILED,
                        Map.of("target", name)));
    }

    private void deliver(PlayerRef looker, MessageKey key, Map<String, String> args) {
        sink.deliver(looker, messages.resolve(looker, key, args));
    }

    public record PlayerHeads(List<PlayerRef> players) {

        public PlayerHeads {
            players = List.copyOf(Objects.requireNonNull(players, "players"));
        }
    }
}
