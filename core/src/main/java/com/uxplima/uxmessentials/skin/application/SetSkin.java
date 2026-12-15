package com.uxplima.uxmessentials.skin.application;

import java.time.Clock;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.application.permission.ContentPermissions;
import com.uxplima.uxmessentials.shared.application.port.Cooldowns;
import com.uxplima.uxmessentials.shared.application.port.Cooldowns.CooldownKind;
import com.uxplima.uxmessentials.shared.application.port.Cooldowns.CooldownStartPhase;
import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.application.port.Permissions;
import com.uxplima.uxmessentials.shared.application.port.SkinTextures;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.SkinTexture;
import com.uxplima.uxmessentials.skin.application.port.SkinRepository;
import com.uxplima.uxmessentials.skin.application.port.SkinUploads;
import com.uxplima.uxmessentials.skin.application.port.SkinView;
import com.uxplima.uxmessentials.skin.domain.PlayerSkin;
import com.uxplima.uxmessentials.skin.domain.SkinModel;
import com.uxplima.uxmessentials.skin.domain.SkinPolicy;
import com.uxplima.uxmessentials.skin.domain.SkinSource;
import com.uxplima.uxmessentials.skin.domain.event.SkinChanged;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class SetSkin {

    private static final String FEATURE = "skin";

    private final SkinRepository repository;
    private final SkinTextures textures;
    private final NamedSkins names;
    private final SkinUploads uploads;
    private final SkinView view;
    private final Permissions permissions;
    private final Cooldowns cooldowns;
    private final DomainEventPublisher events;
    private final SkinConfig config;
    private final Clock clock;

    public SetSkin(
            SkinRepository repository,
            SkinTextures textures,
            NamedSkins names,
            SkinUploads uploads,
            SkinView view,
            Permissions permissions,
            Cooldowns cooldowns,
            DomainEventPublisher events,
            SkinConfig config,
            Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.textures = Objects.requireNonNull(textures, "textures");
        this.names = Objects.requireNonNull(names, "names");
        this.uploads = Objects.requireNonNull(uploads, "uploads");
        this.view = Objects.requireNonNull(view, "view");
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.cooldowns = Objects.requireNonNull(cooldowns, "cooldowns");
        this.events = Objects.requireNonNull(events, "events");
        this.config = Objects.requireNonNull(config, "config");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public Outcome set(PlayerRef actor, PlayerRef target, SkinSource source, SkinModel model) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(model, "model");
        Outcome refusal = refuse(actor, target, source);
        if (refusal != Outcome.APPLIED) {
            return refusal;
        }
        Optional<SkinTexture> resolved = resolve(source, model);
        if (resolved.isEmpty()) {
            return source instanceof SkinSource.ByName ? Outcome.NOT_FOUND : Outcome.LOOKUP_FAILED;
        }
        apply(actor, target, source, model, resolved.get());
        return Outcome.APPLIED;
    }

    private Outcome refuse(PlayerRef actor, PlayerRef target, SkinSource source) {
        if (!sourceEnabled(source)) {
            return Outcome.DISABLED_SOURCE;
        }
        SkinPolicy policy = config.policy();
        if (policy.blocked(source.value())) {
            return Outcome.BLOCKED;
        }
        if (source instanceof SkinSource.ByUrl url && !policy.urlAllowed(url.url())) {
            return Outcome.URL_NOT_ALLOWED;
        }
        if (source instanceof SkinSource.ByName name
                && policy.restricted(name.username())
                && !actor.isSystem()
                && !permissions.has(actor, restrictedNode(name.username()))) {
            return Outcome.NO_PERMISSION;
        }
        if (actor.equals(target) && cooldowns.check(actor, kind()).isErr()) {
            return Outcome.ON_COOLDOWN;
        }
        return Outcome.APPLIED;
    }

    private static String restrictedNode(String skinName) {
        return ContentPermissions.skinName(skinName.toLowerCase(Locale.ROOT));
    }

    private boolean sourceEnabled(SkinSource source) {
        return switch (source) {
            case SkinSource.ByName ignored -> config.nameSource();
            case SkinSource.ByUrl ignored -> config.urlSource();
            case SkinSource.ByFile ignored -> config.fileSource();
            case SkinSource.Bedrock ignored -> config.bedrockSource();
            case SkinSource.Fallback ignored -> true;
        };
    }

    private Optional<SkinTexture> resolve(SkinSource source, SkinModel model) {
        return switch (source) {
            case SkinSource.ByName name -> names.byName(name.username());
            case SkinSource.ByUrl url -> uploads.fromUrl(url.url(), model);
            case SkinSource.ByFile file -> uploads.fromFile(file.fileName(), model);
            case SkinSource.Bedrock ignored -> Optional.empty();
            case SkinSource.Fallback fallback -> textures.fetchNow(fallback.name());
        };
    }

    private void apply(PlayerRef actor, PlayerRef target, SkinSource source, SkinModel model, SkinTexture texture) {
        PlayerSkin skin = new PlayerSkin(target, source, texture, model, clock.instant());
        repository.save(skin);
        view.apply(target, texture, model);
        if (actor.equals(target)) {
            cooldowns.stamp(actor, kind());
        }
        events.publish(new SkinChanged(target, source, skin.appliedAt()));
    }

    private CooldownKind kind() {
        return new CooldownKind(FEATURE, config.cooldown().toSeconds(), CooldownStartPhase.TELEPORT);
    }

    public enum Outcome {
        APPLIED,
        DISABLED_SOURCE,
        BLOCKED,
        URL_NOT_ALLOWED,
        NO_PERMISSION,
        ON_COOLDOWN,
        NOT_FOUND,
        LOOKUP_FAILED
    }
}
