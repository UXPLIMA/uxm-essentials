package com.uxplima.uxmessentials.kits.adapter.inbound.gui;

import java.util.Arrays;
import java.util.List;

import org.jspecify.annotations.NullMarked;

@NullMarked
final class KitViewText {

    private KitViewText() {}

    static List<String> splitLines(String input) {
        return input.equalsIgnoreCase("none") ? List.of() : Arrays.asList(input.split("\\|"));
    }
}
