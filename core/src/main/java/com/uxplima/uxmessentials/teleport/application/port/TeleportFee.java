package com.uxplima.uxmessentials.teleport.application.port;

import java.math.BigDecimal;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;
import com.uxplima.uxmessentials.teleport.domain.TeleportError;

public interface TeleportFee {

    TeleportFee FREE = new TeleportFee() {
        @Override
        public boolean canAfford(PlayerRef who, BigDecimal amount) {
            return true;
        }

        @Override
        public CompletionStage<Result<Unit, TeleportError>> charge(PlayerRef who, BigDecimal amount) {
            return CompletableFuture.completedFuture(Result.ok());
        }

        @Override
        public CompletionStage<Result<Unit, TeleportError>> refund(PlayerRef who, BigDecimal amount) {
            return CompletableFuture.completedFuture(Result.ok());
        }

        @Override
        public String format(BigDecimal amount) {
            return amount.toPlainString();
        }
    };

    boolean canAfford(PlayerRef who, BigDecimal amount);

    CompletionStage<Result<Unit, TeleportError>> charge(PlayerRef who, BigDecimal amount);

    CompletionStage<Result<Unit, TeleportError>> refund(PlayerRef who, BigDecimal amount);

    String format(BigDecimal amount);
}
