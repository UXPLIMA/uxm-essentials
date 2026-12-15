package com.uxplima.uxmessentials.homes.adapter;

import java.util.Objects;

import com.uxplima.uxmessentials.homes.adapter.inbound.gui.HomeListMenu;
import com.uxplima.uxmessentials.homes.adapter.outbound.api.HomeApiWrites;
import com.uxplima.uxmessentials.homes.application.HomeAdmin;
import com.uxplima.uxmessentials.homes.application.InviteToHome;
import com.uxplima.uxmessentials.homes.application.SetHomeServer;
import com.uxplima.uxmessentials.homes.application.UninviteFromHome;
import com.uxplima.uxmessentials.homes.application.VisitHome;
import com.uxplima.uxmessentials.homes.application.port.HomeRepository;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record HomeServices(
        HomeListMenu homeList,
        HomeAdmin homeAdmin,
        VisitHome visitHome,
        InviteToHome inviteToHome,
        UninviteFromHome uninviteFromHome,
        PlayerLookup players,
        HomeRepository repository,
        HomeApiWrites apiWrites,
        SetHomeServer setHomeServer) {

    public HomeServices {
        Objects.requireNonNull(homeList, "homeList");
        Objects.requireNonNull(homeAdmin, "homeAdmin");
        Objects.requireNonNull(visitHome, "visitHome");
        Objects.requireNonNull(inviteToHome, "inviteToHome");
        Objects.requireNonNull(uninviteFromHome, "uninviteFromHome");
        Objects.requireNonNull(players, "players");
        Objects.requireNonNull(repository, "repository");
        Objects.requireNonNull(apiWrites, "apiWrites");
        Objects.requireNonNull(setHomeServer, "setHomeServer");
    }
}
