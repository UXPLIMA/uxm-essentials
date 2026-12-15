package com.uxplima.uxmessentials.economy.application.port;

import java.util.UUID;

import com.uxplima.uxmessentials.economy.domain.Banknote;

public interface BanknoteStore {

    void register(Banknote banknote);

    boolean redeem(UUID token);
}
