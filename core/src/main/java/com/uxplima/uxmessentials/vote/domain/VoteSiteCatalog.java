package com.uxplima.uxmessentials.vote.domain;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

public record VoteSiteCatalog(List<VoteSiteSpec> sites) {

    public VoteSiteCatalog {
        Objects.requireNonNull(sites, "sites");
        sites = List.copyOf(sites);
    }

    public static VoteSiteCatalog empty() {
        return new VoteSiteCatalog(List.of());
    }

    public Optional<VoteSiteSpec> forName(String name) {
        Objects.requireNonNull(name, "name");
        String lower = name.toLowerCase(Locale.ROOT);
        return sites.stream()
                .filter(s -> s.name().toLowerCase(Locale.ROOT).equals(lower))
                .findFirst();
    }

    public Optional<VoteSiteSpec> forService(String service) {
        Objects.requireNonNull(service, "service");
        String lower = service.toLowerCase(Locale.ROOT);
        return sites.stream()
                .filter(s -> s.service().toLowerCase(Locale.ROOT).equals(lower))
                .findFirst();
    }
}
