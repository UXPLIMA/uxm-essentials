package com.uxplima.uxmessentials.itemworld.application;

import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.itemworld.domain.AmountSpec;
import com.uxplima.uxmessentials.itemworld.domain.ItemQuery;
import com.uxplima.uxmessentials.itemworld.domain.ItemWorldError;
import com.uxplima.uxmessentials.shared.domain.Result;

public final class GiveCapPolicy {

    private final ItemworldConfig config;

    public GiveCapPolicy(ItemworldConfig config) {
        this.config = Objects.requireNonNull(config, "config");
    }

    public Result<Validated, ItemWorldError> validateGive(String rawItem, int requestedAmount) {
        return validate(rawItem, requestedAmount, config.giveCap());
    }

    public Result<AmountSpec, ItemWorldError> validateMore(int requestedAmount) {
        return AmountSpec.of(requestedAmount, config.moreCap())
                .<Result<AmountSpec, ItemWorldError>>map(Result::ok)
                .orElseGet(() -> Result.err(ItemWorldError.AMOUNT_OUT_OF_RANGE));
    }

    private Result<Validated, ItemWorldError> validate(String rawItem, int requestedAmount, int cap) {
        Optional<ItemQuery> item = ItemQuery.parse(rawItem);
        if (item.isEmpty()) {
            return Result.err(ItemWorldError.UNKNOWN_ITEM);
        }
        Optional<AmountSpec> amount = AmountSpec.of(requestedAmount, cap);
        if (amount.isEmpty()) {
            return Result.err(ItemWorldError.AMOUNT_OUT_OF_RANGE);
        }
        boolean auditWorthy = requestedAmount >= config.giveAuditThreshold();
        return Result.ok(new Validated(item.get(), amount.get(), auditWorthy));
    }

    public record Validated(ItemQuery item, AmountSpec amount, boolean auditWorthy) {
        public Validated {
            Objects.requireNonNull(item, "item");
            Objects.requireNonNull(amount, "amount");
        }
    }
}
