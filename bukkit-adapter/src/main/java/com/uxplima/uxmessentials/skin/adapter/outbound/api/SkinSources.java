package com.uxplima.uxmessentials.skin.adapter.outbound.api;

import com.uxplima.uxmessentials.skin.domain.SkinSource;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class SkinSources {

    private SkinSources() {}

    public static String typeOf(SkinSource source) {
        return switch (source) {
            case SkinSource.ByName ignored -> "BY_NAME";
            case SkinSource.ByUrl ignored -> "BY_URL";
            case SkinSource.ByFile ignored -> "BY_FILE";
            case SkinSource.Bedrock ignored -> "BEDROCK";
            case SkinSource.Fallback ignored -> "FALLBACK";
        };
    }
}
