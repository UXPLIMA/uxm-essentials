package com.uxplima.uxmessentials.shared.application.port;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface PlayerDataStore {

    enum NumericOp {
        SET,

        ADD,

        SUB,

        MUL,

        DIV
    }

    Optional<String> get(UUID player, String key);

    double number(UUID player, String key, double fallback);

    void set(UUID player, String key, String value);

    double apply(UUID player, String key, NumericOp op, double operand);

    void remove(UUID player, String key);

    Map<String, String> all(UUID player);
}
