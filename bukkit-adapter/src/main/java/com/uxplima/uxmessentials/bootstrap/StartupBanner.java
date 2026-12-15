package com.uxplima.uxmessentials.bootstrap;

import java.util.List;
import java.util.Objects;

import org.jspecify.annotations.NullMarked;

@NullMarked
final class StartupBanner {

    static final int WIDTH = 60;

    private StartupBanner() {}

    static List<String> lines(String version) {
        Objects.requireNonNull(version, "version");
        return List.of(
                "╔" + "═".repeat(WIDTH - 2) + "╗",
                boxed(""),
                boxed("   ██╗   ██╗██╗  ██╗███╗   ███╗"),
                boxed("   ██║   ██║╚██╗██╔╝████╗ ████║"),
                boxed("   ██║   ██║ ╚███╔╝ ██╔████╔██║"),
                boxed("   ██║   ██║ ██╔██╗ ██║╚██╔╝██║"),
                boxed("   ╚██████╔╝██╔╝ ██╗██║ ╚═╝ ██║"),
                boxed("    ╚═════╝ ╚═╝  ╚═╝╚═╝     ╚═╝"),
                boxed(""),
                boxed("   Essentials v" + version),
                boxed("   Author: uxplima"),
                boxed(""),
                "╚" + "═".repeat(WIDTH - 2) + "╝");
    }

    private static String boxed(String text) {
        int room = WIDTH - 2;
        return "║" + text + " ".repeat(Math.max(1, room - text.length())) + "║";
    }
}
