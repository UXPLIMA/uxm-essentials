package com.uxplima.uxmessentials.moderation.application;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.moderation.domain.ModerationError;
import com.uxplima.uxmessentials.moderation.domain.PunishmentTemplate;
import com.uxplima.uxmessentials.shared.domain.Result;

public final class ResolveTemplate {

    private final Map<String, PunishmentTemplate> byName;

    public ResolveTemplate(Map<String, PunishmentTemplate> templates) {
        Objects.requireNonNull(templates, "templates");
        Map<String, PunishmentTemplate> folded = new LinkedHashMap<>();
        templates.forEach((name, template) -> {
            Objects.requireNonNull(name, "template name");
            Objects.requireNonNull(template, "template");
            folded.put(name.toLowerCase(Locale.ROOT), template);
        });
        this.byName = Map.copyOf(folded);
    }

    public Result<PunishmentTemplate, ModerationError> resolve(String name) {
        Objects.requireNonNull(name, "name");
        PunishmentTemplate template = byName.get(name.toLowerCase(Locale.ROOT));
        return template == null ? Result.err(ModerationError.UNKNOWN_TEMPLATE) : Result.ok(template);
    }

    public List<String> names() {
        return byName.values().stream()
                .map(PunishmentTemplate::name)
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
    }
}
