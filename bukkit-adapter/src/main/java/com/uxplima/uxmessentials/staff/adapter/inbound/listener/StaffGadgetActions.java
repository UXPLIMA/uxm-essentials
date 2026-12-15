package com.uxplima.uxmessentials.staff.adapter.inbound.listener;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.staff.adapter.StaffGadget;
import com.uxplima.uxmessentials.staff.adapter.inbound.gui.StaffExamineMenu;
import com.uxplima.uxmessentials.staff.adapter.inbound.gui.StaffPlayerMenu;
import com.uxplima.uxmessentials.staff.adapter.outbound.StaffFollowService;
import com.uxplima.uxmessentials.staff.application.port.StaffFreeze;
import com.uxplima.uxmessentials.staff.application.port.StaffTeleport;
import com.uxplima.uxmessentials.staff.application.port.StaffVanish;
import com.uxplima.uxmessentials.staff.domain.StaffMessageKey;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class StaffGadgetActions {

    private final StaffVanish vanish;
    private final StaffFreeze freeze;
    private final StaffTeleport teleport;
    private final StaffFollowService follow;
    private final StaffExamineMenu examineMenu;
    private final StaffPlayerMenu playerMenu;
    private final Scheduler scheduler;
    private final Server server;
    private final Notifier notifier;

    public StaffGadgetActions(
            StaffVanish vanish,
            StaffFreeze freeze,
            StaffTeleport teleport,
            StaffFollowService follow,
            StaffExamineMenu examineMenu,
            StaffPlayerMenu playerMenu,
            Scheduler scheduler,
            Server server,
            Notifier notifier) {
        this.vanish = Objects.requireNonNull(vanish, "vanish");
        this.freeze = Objects.requireNonNull(freeze, "freeze");
        this.teleport = Objects.requireNonNull(teleport, "teleport");
        this.follow = Objects.requireNonNull(follow, "follow");
        this.examineMenu = Objects.requireNonNull(examineMenu, "examineMenu");
        this.playerMenu = Objects.requireNonNull(playerMenu, "playerMenu");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.server = Objects.requireNonNull(server, "server");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    void onAir(StaffGadget gadget, Player player, PlayerRef who) {
        switch (gadget) {
            case VANISH -> vanish.setVanished(who, !player.isInvisible());
            case EXAMINE -> openExamine(player);
            case COMPASS -> openNavigator(player);
            case FREEZE, FOLLOW -> notifier.send(who, StaffMessageKey.STAFF_GADGET_NO_TARGET);
        }
    }

    private void openNavigator(Player looker) {
        scheduler.onGlobal(() -> {
            List<PlayerRef> roster = server.getOnlinePlayers().stream()
                    .filter(online -> !online.getUniqueId().equals(looker.getUniqueId()))
                    .filter(looker::canSee)
                    .map(BukkitRefs::toRef)
                    .collect(Collectors.toList());
            playerMenu.openNavigator(looker, roster);
        });
    }

    void onPlayer(StaffGadget gadget, Player actor, PlayerRef who, Player targetPlayer, PlayerRef targetRef) {
        switch (gadget) {
            case FREEZE -> freeze.toggle(who, targetRef);
            case FOLLOW -> follow(actor, who, targetPlayer);
            case COMPASS -> teleport(who, targetPlayer, targetRef);
            case VANISH -> vanish.setVanished(who, !actor.isInvisible());
            case EXAMINE -> openExamine(actor);
        }
    }

    private void openExamine(Player who) {
        scheduler.onGlobal(() -> {
            List<PlayerRef> roster =
                    server.getOnlinePlayers().stream().map(BukkitRefs::toRef).collect(Collectors.toList());
            examineMenu.open(who, roster);
        });
    }

    private void follow(Player actor, PlayerRef who, Player targetPlayer) {
        if (actor.getUniqueId().equals(targetPlayer.getUniqueId())) {
            return;
        }
        boolean started = follow.toggle(actor, targetPlayer);
        StaffMessageKey key = started ? StaffMessageKey.STAFF_FOLLOW_ON : StaffMessageKey.STAFF_FOLLOW_OFF;
        notifier.send(who, key, Map.of("target", targetPlayer.getName()));
    }

    private void teleport(PlayerRef who, Player targetPlayer, PlayerRef targetRef) {
        String name = targetPlayer.getName();
        var unused = teleport.teleportTo(who, targetRef)
                .thenAccept(ok -> notifier.send(
                        who,
                        ok ? StaffMessageKey.STAFF_TELEPORTED : StaffMessageKey.STAFF_TELEPORT_FAILED,
                        Map.of("target", name)));
    }
}
