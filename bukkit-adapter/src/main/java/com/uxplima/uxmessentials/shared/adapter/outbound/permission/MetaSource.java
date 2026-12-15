package com.uxplima.uxmessentials.shared.adapter.outbound.permission;

import java.util.OptionalLong;
import java.util.UUID;

import org.jspecify.annotations.NullMarked;

@NullMarked
public interface MetaSource {

    OptionalLong metaValue(UUID who, String familyNode);

    static MetaSource none() {
        return (who, familyNode) -> OptionalLong.empty();
    }
}
