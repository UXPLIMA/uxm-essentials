package com.uxplima.uxmessentials.api.query;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import com.uxplima.uxmessentials.api.view.UxmHologram;

public interface UxmHologramsQuery {

    CompletableFuture<List<UxmHologram>> list();

    CompletableFuture<Optional<UxmHologram>> get(String name);

    CompletableFuture<Boolean> exists(String name);
}
