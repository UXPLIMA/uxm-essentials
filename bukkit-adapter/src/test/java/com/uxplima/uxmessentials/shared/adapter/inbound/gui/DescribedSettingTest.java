package com.uxplima.uxmessentials.shared.adapter.inbound.gui;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.bukkit.Material;
import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import com.uxplima.uxmessentials.shared.adapter.outbound.message.CatalogMessages;
import com.uxplima.uxmessentials.shared.adapter.outbound.message.ClientLocales;
import com.uxplima.uxmessentials.shared.adapter.outbound.message.HoconLocaleCatalog;
import com.uxplima.uxmessentials.shared.adapter.outbound.message.LocaleResolver;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.ThemeFile;
import com.uxplima.uxmessentials.shared.application.port.LocaleStore;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.menu.property.EditableProperty;
import com.uxplima.uxmlib.menu.property.PropertyClick;
import com.uxplima.uxmlib.text.style.SmallCaps;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** A setting in an editor draws its own description, with the value the player recognises. */
class DescribedSettingTest {

    private static final String LINES = "hologram.gui.prop.lines";

    @TempDir
    Path messagesDir;

    private PlayerMock viewer;
    private GuiText guiText;

    @BeforeEach
    void start() {
        ServerMock server = MockBukkit.mock();
        viewer = server.addPlayer("Viewer");
        HoconLocaleCatalog catalog = new HoconLocaleCatalog(new Quiet(), messagesDir, ThemeFile::shippedTheme);
        guiText = new GuiText(
                new CatalogMessages(catalog, new LocaleResolver(new NoChoices(), new ClientLocales(), Locale.ENGLISH)));
    }

    @AfterEach
    void stop() {
        MockBukkit.unmock();
    }

    @Test
    void aSettingDrawsItsOwnDescription() {
        String drawn = drawn(new Setting(Optional.empty(), "2"));

        assertThat(drawn)
                .contains(SmallCaps.of("the text the hologram shows"))
                .contains(SmallCaps.of("current") + " 2");
    }

    @Test
    void aListShowsItsEntriesRatherThanHowManyThereAre() {
        String drawn = drawn(new Setting(Optional.of(Component.text("hello, world")), "2"));

        assertThat(drawn)
                .contains(SmallCaps.of("current") + " hello, world")
                .doesNotContain(SmallCaps.of("current") + " 2");
    }

    @Test
    void aSettingThatHoldsNothingSaysNone() {
        String drawn = drawn(new Setting(Optional.empty(), ""));

        assertThat(drawn).contains(SmallCaps.of("current") + " " + SmallCaps.of("none"));
    }

    @Test
    void aListThatHoldsNothingSaysNone() {
        String drawn = drawn(new Setting(Optional.of(Component.empty()), "0"));

        assertThat(drawn).contains(SmallCaps.of("current") + " " + SmallCaps.of("none"));
    }

    private String drawn(EditableProperty setting) {
        EditableProperty described =
                DescribedSetting.all(guiText, List.of(setting)).getFirst();
        Component line = described.drawnValue(viewer).orElseThrow();
        return PlainTextComponentSerializer.plainText().serialize(line).replace("‌", "");
    }

    /** A setting labelled with the text-lines key that paints {@code painted} and counts {@code plain}. */
    private record Setting(Optional<Component> painted, String plain) implements EditableProperty {

        @Override
        public String label() {
            return LINES;
        }

        @Override
        public String valueLore(Player viewer) {
            return plain;
        }

        @Override
        public Optional<Component> drawnValue(Player viewer) {
            return painted;
        }

        @Override
        public Material icon() {
            return Material.WRITABLE_BOOK;
        }

        @Override
        public void onClick(PropertyClick click) {}
    }

    private static final class NoChoices implements LocaleStore {

        @Override
        public Optional<Locale> override(PlayerRef player) {
            return Optional.empty();
        }

        @Override
        public void setOverride(PlayerRef player, Locale locale) {}

        @Override
        public void clearOverride(PlayerRef player) {}
    }

    private static final class Quiet implements Logger {

        @Override
        public void info(String message, Object... args) {}

        @Override
        public void warn(String message, Object... args) {}

        @Override
        public void error(String message, Throwable cause) {}

        @Override
        public void debug(String message, Object... args) {}
    }
}
