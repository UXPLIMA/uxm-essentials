package com.uxplima.uxmessentials.api.bukkit.menu;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.jspecify.annotations.NullMarked;

@NullMarked
public interface MenuView {

    UUID viewerId();

    String viewerName();

    UUID executorId();

    int page();

    int pageCount();

    Map<String, String> arguments();

    <T> Optional<T> entry(Class<T> type);

    <T> Optional<T> subject(Class<T> type);
}
