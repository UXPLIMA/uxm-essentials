package com.uxplima.uxmessentials.trade.application;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.trade.application.port.TradeEconomy;
import com.uxplima.uxmessentials.trade.application.port.TradeExperience;
import com.uxplima.uxmessentials.trade.domain.ExperienceTransfer;
import com.uxplima.uxmessentials.trade.domain.MoneyTransfer;
import com.uxplima.uxmessentials.trade.domain.TradeOffer;
import com.uxplima.uxmessentials.trade.domain.TradeSession;
import com.uxplima.uxmessentials.trade.domain.TradeSide;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class TradeSettlement {

    private final TradeEconomy economy;
    private final TradeExperience experience;

    public TradeSettlement(TradeEconomy economy, TradeExperience experience) {
        this.economy = Objects.requireNonNull(economy, "economy");
        this.experience = Objects.requireNonNull(experience, "experience");
    }

    public static List<MoneyTransfer> transfers(TradeSession session) {
        Objects.requireNonNull(session, "session");
        List<MoneyTransfer> legs = new ArrayList<>();
        for (TradeSide side : TradeSide.values()) {
            TradeOffer offer = session.offer(side);
            for (Map.Entry<String, BigDecimal> entry : offer.money().entrySet()) {
                if (entry.getValue().signum() > 0) {
                    legs.add(new MoneyTransfer(side, entry.getKey(), entry.getValue()));
                }
            }
        }
        return legs;
    }

    public static List<ExperienceTransfer> experienceTransfers(TradeSession session) {
        Objects.requireNonNull(session, "session");
        List<ExperienceTransfer> legs = new ArrayList<>();
        for (TradeSide side : TradeSide.values()) {
            long points = session.offer(side).experience();
            if (points > 0) {
                legs.add(new ExperienceTransfer(side, points));
            }
        }
        return legs;
    }

    public boolean settle(TradeSession session) {
        Objects.requireNonNull(session, "session");
        List<MoneyTransfer> moneyLegs = transfers(session);
        List<ExperienceTransfer> experienceLegs = experienceTransfers(session);
        List<ExperienceTransfer> heldExperience = new ArrayList<>(experienceLegs.size());
        for (ExperienceTransfer leg : experienceLegs) {
            if (experience.withdraw(payer(session, leg), leg.points())) {
                heldExperience.add(leg);
            } else {
                refundExperience(session, heldExperience);
                return false;
            }
        }
        if (!affordable(session, moneyLegs)) {
            refundExperience(session, heldExperience);
            return false;
        }
        List<MoneyTransfer> movedMoney = new ArrayList<>(moneyLegs.size());
        for (MoneyTransfer leg : moneyLegs) {
            if (economy.transfer(payer(session, leg), recipient(session, leg), leg.amount(), leg.currencyId())) {
                movedMoney.add(leg);
            } else {
                reverse(session, movedMoney);
                refundExperience(session, heldExperience);
                return false;
            }
        }
        for (ExperienceTransfer leg : heldExperience) {
            experience.deposit(recipient(session, leg), leg.points());
        }
        return true;
    }

    private boolean affordable(TradeSession session, List<MoneyTransfer> legs) {
        for (MoneyTransfer leg : legs) {
            if (!economy.canAfford(payer(session, leg), leg.amount(), leg.currencyId())) {
                return false;
            }
        }
        return true;
    }

    private void reverse(TradeSession session, List<MoneyTransfer> moved) {
        for (MoneyTransfer leg : moved) {
            economy.transfer(recipient(session, leg), payer(session, leg), leg.amount(), leg.currencyId());
        }
    }

    private void refundExperience(TradeSession session, List<ExperienceTransfer> held) {
        for (ExperienceTransfer leg : held) {
            experience.deposit(payer(session, leg), leg.points());
        }
    }

    private static PlayerRef payer(TradeSession session, MoneyTransfer leg) {
        return session.participant(leg.payer());
    }

    private static PlayerRef recipient(TradeSession session, MoneyTransfer leg) {
        return session.participant(leg.recipient());
    }

    private static PlayerRef payer(TradeSession session, ExperienceTransfer leg) {
        return session.participant(leg.payer());
    }

    private static PlayerRef recipient(TradeSession session, ExperienceTransfer leg) {
        return session.participant(leg.recipient());
    }
}
