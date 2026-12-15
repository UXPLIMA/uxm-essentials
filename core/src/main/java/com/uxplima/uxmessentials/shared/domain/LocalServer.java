package com.uxplima.uxmessentials.shared.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

public record LocalServer(String serverId, List<String> sharedSets) {

    public LocalServer {
        Objects.requireNonNull(serverId, "serverId");
        sharedSets = List.copyOf(sharedSets);
    }

    public Optional<ServerScope> serverScope() {
        String own = "server:" + serverId;
        return ServerScope.isScope(own) ? Optional.of(new ServerScope(own)) : Optional.empty();
    }

    public List<ServerScope> loadedScopes() {
        List<ServerScope> scopes = new ArrayList<>();
        serverScope().ifPresent(scopes::add);
        for (String set : sharedSets) {
            scopes.add(ServerScope.set(set));
        }
        return List.copyOf(scopes);
    }

    public boolean covers(@Nullable ServerScope scope) {
        if (scope == null) {
            return true;
        }
        return scope.shared() ? sharedSets.contains(scope.name()) : scope.name().equals(serverId);
    }

    public List<String> suggestions() {
        List<String> words = new ArrayList<>();
        if (serverScope().isPresent()) {
            words.add("server");
        }
        for (ServerScope scope : loadedScopes()) {
            words.add(scope.value());
        }
        return List.copyOf(words);
    }

    public Optional<ServerScope> parse(String written) {
        String text = Objects.requireNonNull(written, "written").strip();
        if (text.equalsIgnoreCase("server")) {
            return serverScope();
        }
        if (ServerScope.isScope(text)) {
            return Optional.of(new ServerScope(text));
        }
        if (sharedSets.contains(text)) {
            return Optional.of(ServerScope.set(text));
        }
        return Optional.empty();
    }
}
