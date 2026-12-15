package com.uxplima.uxmessentials.rest.bridge;

import java.util.Locale;

import com.uxplima.uxmessentials.api.bukkit.event.UxmEvent;

public final class EventNames {

    private static final String PREFIX = "Uxm";
    private static final String SUFFIX = "Event";

    private EventNames() {}

    public static String of(Class<? extends UxmEvent> type) {
        String context = contextOf(type);
        return context + "." + kebab(withoutContext(stemOf(type.getSimpleName()), context));
    }

    private static String contextOf(Class<? extends UxmEvent> type) {
        String packageName = type.getPackageName();
        return packageName.substring(packageName.lastIndexOf('.') + 1);
    }

    private static String stemOf(String simpleName) {
        String stem = simpleName;
        if (stem.startsWith(PREFIX)) {
            stem = stem.substring(PREFIX.length());
        }
        if (stem.endsWith(SUFFIX)) {
            stem = stem.substring(0, stem.length() - SUFFIX.length());
        }
        return stem;
    }

    private static String withoutContext(String stem, String context) {
        if (stem.length() <= context.length()) {
            return stem;
        }
        String start = stem.substring(0, context.length()).toLowerCase(Locale.ROOT);
        return start.equals(context) ? stem.substring(context.length()) : stem;
    }

    static String kebab(String camel) {
        StringBuilder name = new StringBuilder();
        for (int at = 0; at < camel.length(); at++) {
            char letter = camel.charAt(at);
            if (Character.isUpperCase(letter) && at > 0) {
                name.append('-');
            }
            name.append(Character.toLowerCase(letter));
        }
        return name.toString();
    }
}
