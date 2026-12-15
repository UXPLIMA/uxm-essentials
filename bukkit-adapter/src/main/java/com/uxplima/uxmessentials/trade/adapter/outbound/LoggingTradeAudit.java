package com.uxplima.uxmessentials.trade.adapter.outbound;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.trade.application.TradeReceipt;
import com.uxplima.uxmessentials.trade.application.port.TradeAudit;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class LoggingTradeAudit implements TradeAudit {

    private final Logger audit;

    public LoggingTradeAudit(Logger audit) {
        this.audit = Objects.requireNonNull(audit, "audit");
    }

    @Override
    public void completed(TradeReceipt receipt) {
        Objects.requireNonNull(receipt, "receipt");
        audit.info(
                "event=trade_completed initiator={} initiator_name={} partner={} partner_name={} "
                        + "initiator_items={} partner_items={} initiator_money={} partner_money={} "
                        + "initiator_exp={} partner_exp={}",
                receipt.initiator().uuid(),
                receipt.initiator().name(),
                receipt.partner().uuid(),
                receipt.partner().name(),
                receipt.initiatorItems(),
                receipt.partnerItems(),
                money(receipt.initiatorMoney()),
                money(receipt.partnerMoney()),
                receipt.initiatorExperience(),
                receipt.partnerExperience());
    }

    private static String money(Map<String, BigDecimal> staked) {
        if (staked.isEmpty()) {
            return "none";
        }
        return staked.entrySet().stream()
                .map(entry -> entry.getKey() + ":" + entry.getValue().toPlainString())
                .collect(Collectors.joining(","));
    }
}
