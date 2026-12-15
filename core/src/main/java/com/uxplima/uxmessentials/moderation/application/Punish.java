package com.uxplima.uxmessentials.moderation.application;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.moderation.domain.ModerationError;
import com.uxplima.uxmessentials.moderation.domain.PunishmentTemplate;
import com.uxplima.uxmessentials.moderation.domain.SanctionDuration;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;

public final class Punish {

    private final ResolveTemplate templates;
    private final Ban ban;
    private final TempBan tempBan;
    private final Notifier notifier;

    public Punish(ResolveTemplate templates, Ban ban, TempBan tempBan, Notifier notifier) {
        this.templates = Objects.requireNonNull(templates, "templates");
        this.ban = Objects.requireNonNull(ban, "ban");
        this.tempBan = Objects.requireNonNull(tempBan, "tempBan");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public Result<PunishmentTemplate, ModerationError> punish(
            PlayerRef actor, PlayerRef target, String templateName, boolean silent) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(templateName, "templateName");
        Result<PunishmentTemplate, ModerationError> resolved = templates.resolve(templateName);
        if (resolved.isErr()) {
            notifier.send(actor, resolved.errorOrThrow().messageKey(), Map.of("template", templateName));
            return resolved;
        }
        apply(actor, target, resolved.orElseThrow(), silent);
        return resolved;
    }

    public List<String> templateNames() {
        return templates.names();
    }

    private void apply(PlayerRef actor, PlayerRef target, PunishmentTemplate template, boolean silent) {
        Optional<String> reason = Optional.of(template.reason());
        if (template.duration().isPresent()) {
            tempBan.tempban(
                    actor, target, SanctionDuration.format(template.duration().get()), reason, silent);
        } else {
            ban.ban(actor, target, reason, silent);
        }
    }
}
