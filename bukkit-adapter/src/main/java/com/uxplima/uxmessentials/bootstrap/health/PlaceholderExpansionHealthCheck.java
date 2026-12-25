package com.uxplima.uxmessentials.bootstrap.health;

import java.util.Objects;
import java.util.function.BooleanSupplier;

import com.uxplima.uxmessentials.shared.application.health.HealthCheck;
import com.uxplima.uxmessentials.shared.application.health.HealthResult;
import com.uxplima.uxmessentials.shared.domain.message.DoctorMessageKey;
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
            return currentForm.getAsBoolean()
                    ? HealthResult.ok(DoctorMessageKey.PLACEHOLDERS_PUBLISHED)
                    : HealthResult.warn(DoctorMessageKey.PLACEHOLDERS_OLD_FORM);
        }
        if (!placeholderApiPresent.getAsBoolean()) {
            return HealthResult.warn(DoctorMessageKey.PLACEHOLDERS_ABSENT);
        }
        return HealthResult.warn(
                groupsEnabled.getAsBoolean()
                        ? DoctorMessageKey.PLACEHOLDERS_TAKEN
                        : DoctorMessageKey.PLACEHOLDERS_NO_GROUP);
    }
}
