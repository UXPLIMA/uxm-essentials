package com.uxplima.uxmessentials.communication.domain;

import java.util.Locale;
import java.util.Objects;

public final class AdvancementFilter {

    private AdvancementFilter() {}

    public static boolean shouldAnnounce(
            AdvancementNoticeConfig cfg, String key, boolean isRecipe, boolean announceable) {
        Objects.requireNonNull(cfg, "cfg");
        Objects.requireNonNull(key, "key");
        String normalized = key.toLowerCase(Locale.ROOT);
        if (!cfg.enabled()) {
            return false;
        }
        if (cfg.deny().contains(normalized)) {
            return false;
        }
        if (!cfg.allow().isEmpty() && !cfg.allow().contains(normalized)) {
            return false;
        }
        if (cfg.excludeRecipes() && isRecipe) {
            return false;
        }
        if (cfg.onlyAnnounceable() && !announceable) {
            return false;
        }
        return true;
    }

    public static String templateFor(AdvancementNoticeConfig cfg, String key) {
        Objects.requireNonNull(cfg, "cfg");
        Objects.requireNonNull(key, "key");
        return cfg.perAdvancementTemplates().getOrDefault(key.toLowerCase(Locale.ROOT), cfg.template());
    }
}
