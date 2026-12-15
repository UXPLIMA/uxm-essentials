package com.uxplima.uxmessentials.communication.application;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.communication.domain.InfoPage;

public final class InfoRegistry {

    private final Map<String, InfoPage> pages;

    private InfoRegistry(Map<String, InfoPage> pages) {
        this.pages = Map.copyOf(pages);
    }

    public static InfoRegistry empty() {
        return new InfoRegistry(Map.of());
    }

    public static InfoRegistry of(List<InfoPage> pages) {
        Objects.requireNonNull(pages, "pages");
        Map<String, InfoPage> byCommand = new LinkedHashMap<>();
        for (InfoPage page : pages) {
            InfoPage clash = byCommand.putIfAbsent(page.command(), page);
            if (clash != null) {
                throw new IllegalArgumentException("duplicate info page command: " + page.command());
            }
        }
        return new InfoRegistry(byCommand);
    }

    public Optional<InfoPage> find(String command) {
        Objects.requireNonNull(command, "command");
        return Optional.ofNullable(pages.get(command.toLowerCase(Locale.ROOT)));
    }

    public List<InfoPage> all() {
        return List.copyOf(pages.values());
    }

    public boolean isEmpty() {
        return pages.isEmpty();
    }
}
