package com.uxplima.uxmessentials.shared.domain.message;

import java.util.Arrays;
import java.util.Optional;

public enum ReloadMessageKey implements MessageKey {
    PART_CONFIG("admin.reload.part.config"),
    PART_THEME("admin.reload.part.theme"),
    PART_MESSAGES("admin.reload.part.messages"),
    PART_MENU_SOUNDS("admin.reload.part.menu-sounds"),
    PART_MAP_MARKERS("admin.reload.part.map-markers"),
    PART_SERVER_LINKS("admin.reload.part.server-links"),
    PART_TEXT_INPUT("admin.reload.part.text-input"),
    PART_MUTED_COMMANDS("admin.reload.part.muted-commands"),
    PART_HOLOGRAM_WORDS("admin.reload.part.hologram-words"),
    PART_MODULES("admin.reload.part.modules"),
    READ("admin.reload.read"),
    MARKERS("admin.reload.markers"),
    LINKS("admin.reload.links"),
    SECURITY("admin.reload.security"),
    COMMANDS("admin.reload.commands"),
    MUTED("admin.reload.muted"),
    ANNOUNCER("admin.reload.announcer"),
    HOLOGRAMS("admin.reload.holograms"),
    SHOWN("admin.reload.shown"),
    MENUS("admin.reload.menus"),
    NO_HOOK("admin.reload.no-hook"),
    CHANGED("admin.reload.changed"),
    WAITING("admin.reload.waiting"),
    ERRORED("admin.reload.errored");

    private static final String PART = "admin.reload.part.";

    private final String key;

    ReloadMessageKey(String key) {
        this.key = key;
    }

    public static Optional<MessageKey> part(String name) {
        return Arrays.stream(values())
                .filter(line -> line.key.equals(PART + name))
                .<MessageKey>map(line -> line)
                .findFirst();
    }

    @Override
    public String key() {
        return key;
    }
}
