package com.uxplima.uxmessentials.shared.adapter.outbound.papi;

import java.util.Objects;
import java.util.function.Supplier;

import com.uxplima.uxmessentials.shared.application.placeholder.PlaceholderCatalog;
import com.uxplima.uxmessentials.shared.domain.message.TypedText;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class MarkupPass {

    private static final ThreadLocal<int[]> DEPTH = ThreadLocal.withInitial(() -> new int[1]);

    private MarkupPass() {}

    static <T> T during(Supplier<T> fill) {
        Objects.requireNonNull(fill, "fill");
        int[] depth = DEPTH.get();
        depth[0]++;
        try {
            return fill.get();
        } finally {
            depth[0]--;
            if (depth[0] == 0) {
                DEPTH.remove();
            }
        }
    }

    static boolean active() {
        return DEPTH.get()[0] > 0;
    }

    static String shown(String key, String value) {
        if (!active() || PlaceholderCatalog.markup(key)) {
            return value;
        }
        return TypedText.asWords(TypedText.withoutLegacyCodes(value));
    }
}
