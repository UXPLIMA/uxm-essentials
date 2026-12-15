package com.uxplima.uxmessentials.shared.adapter.inbound.gui;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.spongepowered.configurate.CommentedConfigurationNode;
import org.spongepowered.configurate.hocon.HoconConfigurationLoader;

class HubBackItemsTest {

    static List<Arguments> roots() {
        return Map.ofEntries(
                        Map.entry("guard", "modules/guard/gui/guard-regions.conf"),
                        Map.entry("villagers", "modules/villagers/gui/trade-manager.conf"),
                        Map.entry("worlds", "modules/worlds/gui/world-list.conf"),
                        Map.entry("homes", "modules/homes/gui/home-list.conf"),
                        Map.entry("economy", "modules/economy/gui/economy-wallet.conf"),
                        Map.entry("warps", "modules/warps/gui/warp-browse.conf"),
                        Map.entry("kits", "modules/kits/gui/kit-browse.conf"),
                        Map.entry("messaging-mailbox", "modules/messaging/gui/messaging-mailbox.conf"),
                        Map.entry("moderation", "modules/moderation/gui/moderation-active.conf"),
                        Map.entry("itemworld", "modules/itemworld/gui/itemworld-hub.conf"),
                        Map.entry("vaults", "modules/vaults/gui/vault-selector.conf"),
                        Map.entry("communication", "modules/communication/gui/communication-admin.conf"),
                        Map.entry("holograms", "modules/holograms/gui/hologram-list.conf"),
                        Map.entry("npc", "modules/npc/gui/npc-list.conf"),
                        Map.entry("playerwarps", "modules/playerwarps/gui/playerwarp-list.conf"),
                        Map.entry("ranks", "modules/ranks/gui/ranks-panel.conf"),
                        Map.entry("staff", "modules/staff/gui/staff-list.conf"),
                        Map.entry("vote", "modules/vote/gui/vote-sites.conf"))
                .entrySet()
                .stream()
                .map(entry -> Arguments.of(entry.getKey(), entry.getValue()))
                .toList();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("roots")
    void theRootWindowGoesBackToTheHubFromTheCentreOfItsBottomRow(String entry, String resource) throws Exception {
        CommentedConfigurationNode spec = load(resource);
        CommentedConfigurationNode back = spec.node("items", "hub-back");

        assertThat(back.node("slot").getInt(-1)).isEqualTo(centre(spec));
        assertThat(back.node("material").getString()).isEqualTo("FEATHER");
        assertThat(back.node("name").getString()).isEqualTo("@gui.hub.back");
        assertThat(back.node("view").getList(String.class)).containsExactly("from-hub:" + entry);
        assertThat(back.node("click", "left").getList(String.class)).containsExactly("hub-back");
    }

    @org.junit.jupiter.api.Test
    void thePickerAHubTileOpensGoesBackToTheHubFromTheCentre() throws Exception {
        CommentedConfigurationNode spec = load("modules/management/gui/player-picker.conf");
        CommentedConfigurationNode back = spec.node("items", "hub-back");

        assertThat(back.node("slot").getInt(-1)).isEqualTo(centre(spec));
        assertThat(back.node("material").getString()).isEqualTo("FEATHER");
        assertThat(back.node("view").getList(String.class)).containsExactly("picker:has-hub-back");
        assertThat(back.node("click", "left").getList(String.class)).containsExactly("picker:hub-back");
    }

    private static int centre(CommentedConfigurationNode spec) {
        return spec.node("rows").getInt() * 9 - 5;
    }

    private static CommentedConfigurationNode load(String resource) throws Exception {
        InputStream in =
                Objects.requireNonNull(HubBackItemsTest.class.getClassLoader().getResourceAsStream(resource), resource);
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            return HoconConfigurationLoader.builder()
                    .source(() -> reader)
                    .build()
                    .load();
        }
    }
}
