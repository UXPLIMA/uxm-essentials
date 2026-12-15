package com.uxplima.uxmessentials.shared.display;

import java.util.LinkedHashMap;
import java.util.Map;

public final class ShippedColours {

    private static final Map<String, String> ROLES = roles0();

    private ShippedColours() {}

    public static Map<String, String> roles() {
        return ROLES;
    }

    private static Map<String, String> roles0() {
        Map<String, String> colours = new LinkedHashMap<>();
        colours.put("accent", "#00b4ff");
        colours.put("value", "#8fd9ff");
        colours.put("body", "#ffffff");
        colours.put("subtext", "#dde8f0");
        colours.put("muted", "#93a4b3");
        colours.put("dim", "#6b7886");
        colours.put("icon", "#8a93a1");
        colours.put("crumb", "#565f6b");
        colours.put("good", "#2bf5a0");
        colours.put("bad", "#ff2d55");
        colours.put("warn", "#ff9f0a");
        colours.put("money", "#ffe500");
        colours.put("level", "#ffc93c");
        colours.put("cta", "#ffc93c");
        colours.put("info", "#4fd6e8");
        colours.put("rank", "#a259ff");
        colours.put("event", "#ff4fd8");
        colours.put("title", "#ffffff");
        colours.put("emerald", "#45d9a6");
        colours.put("rose", "#ff7aa8");
        colours.put("yellow", "#ffe15c");
        return Map.copyOf(colours);
    }
}
