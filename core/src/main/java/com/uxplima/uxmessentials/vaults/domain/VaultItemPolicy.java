package com.uxplima.uxmessentials.vaults.domain;

import static java.util.stream.Collectors.toUnmodifiableSet;

import java.util.Locale;
import java.util.Objects;
import java.util.Set;

import org.jspecify.annotations.Nullable;

public record VaultItemPolicy(Set<String> blockedMaterials) {

    public VaultItemPolicy {
        Objects.requireNonNull(blockedMaterials, "blockedMaterials");
        blockedMaterials = blockedMaterials.stream()
                .map(name -> name.trim().toLowerCase(Locale.ROOT))
                .collect(toUnmodifiableSet());
    }

    public static VaultItemPolicy allowAll() {
        return new VaultItemPolicy(Set.of());
    }

    public boolean isBlocked(@Nullable String materialName) {
        return materialName != null && blockedMaterials.contains(materialName.toLowerCase(Locale.ROOT));
    }
}
