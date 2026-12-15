package com.uxplima.uxmessentials.shared.adapter.outbound.mapmarker;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import xyz.jpenilla.squaremap.api.Squaremap;

@NullMarked
final class SquaremapProvider {

    private SquaremapProvider() {}

    static @Nullable Squaremap getOrNull(Logger log) {
        try {
            return xyz.jpenilla.squaremap.api.SquaremapProvider.get();
        } catch (IllegalStateException notReady) {
            log.warn("event=squaremap_api_unavailable reason={}", String.valueOf(notReady.getMessage()));
            return null;
        }
    }
}
