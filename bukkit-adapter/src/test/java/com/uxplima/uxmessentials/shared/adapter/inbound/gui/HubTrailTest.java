package com.uxplima.uxmessentials.shared.adapter.inbound.gui;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.bukkit.event.inventory.InventoryCloseEvent;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class HubTrailTest {
    private ServerMock server;
    private PlayerMock alex;
    private final HubTrail trail = new HubTrail();

    @BeforeEach
    void start() {
        server = MockBukkit.mock();
        alex = server.addPlayer("Alex");
    }

    @AfterEach
    void stop() {
        MockBukkit.unmock();
    }

    @Test
    void aPlayerCameFromTheEntryTheyClickedAndNoOther() {
        trail.enter(alex.getUniqueId(), "homes");

        assertThat(trail.cameFrom(alex.getUniqueId(), "homes")).isTrue();
        assertThat(trail.cameFrom(alex.getUniqueId(), "warps")).isFalse();
        assertThat(trail.cameFrom(UUID.randomUUID(), "homes")).isFalse();
    }

    @Test
    void aClearedPlayerCameFromNowhere() {
        trail.enter(alex.getUniqueId(), "homes");

        trail.clear(alex.getUniqueId());

        assertThat(trail.cameFrom(alex.getUniqueId(), "homes")).isFalse();
    }

    @Test
    void goingBackReopensTheHubAndEndsTheFlow() {
        List<PlayerRef> opened = new ArrayList<>();
        trail.attach((player, viewer) -> opened.add(viewer));
        trail.enter(alex.getUniqueId(), "homes");

        trail.back(alex);

        assertThat(opened).containsExactly(new PlayerRef(alex.getUniqueId(), "Alex"));
        assertThat(trail.cameFrom(alex.getUniqueId(), "homes")).isFalse();
    }

    @Test
    void theNextWindowAndAChatPromptKeepTheFlowAndEverythingElseEndsIt() {
        assertThat(HubTrailListener.keepsFlow(InventoryCloseEvent.Reason.OPEN_NEW))
                .isTrue();
        assertThat(HubTrailListener.keepsFlow(InventoryCloseEvent.Reason.PLUGIN))
                .isTrue();
        assertThat(HubTrailListener.keepsFlow(InventoryCloseEvent.Reason.PLAYER))
                .isFalse();
        assertThat(HubTrailListener.keepsFlow(InventoryCloseEvent.Reason.DISCONNECT))
                .isFalse();
        assertThat(HubTrailListener.keepsFlow(InventoryCloseEvent.Reason.DEATH)).isFalse();
    }
}
