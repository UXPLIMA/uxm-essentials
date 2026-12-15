package com.uxplima.uxmessentials.economy.application.port;

import java.math.BigDecimal;
import java.util.Optional;

import com.uxplima.uxmessentials.economy.application.Worth;

public interface WorthOverrideStore {

    void set(String material, BigDecimal price, String currencyId);

    Optional<Worth> find(String material);

    boolean exists(String material);

    boolean remove(String material);
}
