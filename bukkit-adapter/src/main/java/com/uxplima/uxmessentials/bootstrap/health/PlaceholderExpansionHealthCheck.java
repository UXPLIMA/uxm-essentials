package com.uxplima.uxmessentials.bootstrap.health;

import java.util.Objects;
import java.util.function.BooleanSupplier;

import com.uxplima.uxmessentials.shared.application.health.HealthCheck;
import com.uxplima.uxmessentials.shared.application.health.HealthResult;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PlaceholderExpansionHealthCheck implements HealthCheck {

    private final BooleanSupplier published;
    private final BooleanSupplier currentForm;
    private final BooleanSupplier groupsEnabled;
    private final BooleanSupplier placeholderApiPresent;

    public PlaceholderExpansionHealthCheck(
            BooleanSupplier published,
            BooleanSupplier currentForm,
            BooleanSupplier groupsEnabled,
            BooleanSupplier placeholderApiPresent) {
        this.published = Objects.requireNonNull(published, "published");
        this.currentForm = Objects.requireNonNull(currentForm, "currentForm");
        this.groupsEnabled = Objects.requireNonNull(groupsEnabled, "groupsEnabled");
        this.placeholderApiPresent = Objects.requireNonNull(placeholderApiPresent, "placeholderApiPresent");
    }

    @Override
    public String name() {
        return "placeholders";
    }

    @Override
    public HealthResult check() {
        if (published.getAsBoolean()) {
            if (!currentForm.getAsBoolean()) {
                return HealthResult.warn("only the older %uxmessentials_<key>% form answers: the uxm identifier is"
                        + " held by an expansion that is not the one UXM plugins share, or another plugin holds the"
                        + " essentials prefix in it, so %uxm_essentials_<key>% reads as written; the log names which"
                        + " (papi_expansion_not_joined)");
            }
            return HealthResult.ok("published");
        }
        if (!placeholderApiPresent.getAsBoolean()) {
            return HealthResult.warn("PlaceholderAPI is not on this server, so our placeholders publish nothing:"
                    + " every other part of the plugin works");
        }
        if (!groupsEnabled.getAsBoolean()) {
            return HealthResult.warn("PlaceholderAPI is here and no placeholder group is enabled, so nothing was"
                    + " published and every placeholder of ours reads as empty");
        }
        return HealthResult.warn("our placeholders are not held: we could not join the shared uxm expansion and"
                + " another plugin took the uxmessentials identifier, at start or since, so every placeholder of ours"
                + " reads as written; the log names the holder (papi_expansion_not_joined,"
                + " papi_expansion_identifier_taken or papi_expansion_evicted)");
    }
}
