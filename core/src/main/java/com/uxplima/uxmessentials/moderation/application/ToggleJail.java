package com.uxplima.uxmessentials.moderation.application;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.moderation.application.port.JailDirectory;
import com.uxplima.uxmessentials.moderation.application.port.ModerationRepository;
import com.uxplima.uxmessentials.moderation.domain.JailState;
import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;

public final class ToggleJail {

    private final ModerationRepository repository;
    private final JailDirectory jails;
    private final Jail jail;
    private final Unjail unjail;
    private final Notifier notifier;
    private final Optional<String> defaultJail;

    public ToggleJail(
            ModerationRepository repository,
            JailDirectory jails,
            Jail jail,
            Unjail unjail,
            Notifier notifier,
            Optional<String> defaultJail) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.jails = Objects.requireNonNull(jails, "jails");
        this.jail = Objects.requireNonNull(jail, "jail");
        this.unjail = Objects.requireNonNull(unjail, "unjail");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.defaultJail = Objects.requireNonNull(defaultJail, "defaultJail").filter(name -> !name.isBlank());
    }

    public void toggle(PlayerRef actor, PlayerRef target, String jailName, Optional<String> reason) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(jailName, "jailName");
        Objects.requireNonNull(reason, "reason");
        if (repository.loadJail(target) instanceof JailState.Active) {
            unjail.unjail(actor, target);
            return;
        }
        if (!jailName.isBlank()) {
            jail.jail(actor, target, jailName, "", reason);
            return;
        }
        if (defaultJail.isEmpty()) {
            askForJail(actor, ModerationMessageKey.TOGGLEJAIL_NAME_NEEDED, Map.of());
            return;
        }
        String fallback = defaultJail.get();
        if (!jails.exists(fallback)) {
            askForJail(actor, ModerationMessageKey.TOGGLEJAIL_DEFAULT_MISSING, Map.of("jail", fallback));
            return;
        }
        jail.jail(actor, target, fallback, "", reason);
    }

    private void askForJail(PlayerRef actor, MessageKey key, Map<String, String> placeholders) {
        List<String> names = jails.names();
        if (names.isEmpty()) {
            notifier.send(actor, ModerationMessageKey.JAILS_EMPTY);
            return;
        }
        Map<String, String> withJails = new HashMap<>(placeholders);
        withJails.put("jails", String.join(", ", names));
        notifier.send(actor, key, withJails);
    }
}
