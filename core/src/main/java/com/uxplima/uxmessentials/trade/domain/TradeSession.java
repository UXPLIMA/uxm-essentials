package com.uxplima.uxmessentials.trade.domain;

import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class TradeSession {

    private final TradeId id;
    private final PlayerRef initiator;
    private final PlayerRef partner;
    private final TradeOffer initiatorOffer;
    private final TradeOffer partnerOffer;
    private final boolean initiatorConfirmed;
    private final boolean partnerConfirmed;
    private final TradeState state;

    private TradeSession(
            TradeId id,
            PlayerRef initiator,
            PlayerRef partner,
            TradeOffer initiatorOffer,
            TradeOffer partnerOffer,
            boolean initiatorConfirmed,
            boolean partnerConfirmed,
            TradeState state) {
        this.id = Objects.requireNonNull(id, "id");
        this.initiator = Objects.requireNonNull(initiator, "initiator");
        this.partner = Objects.requireNonNull(partner, "partner");
        this.initiatorOffer = Objects.requireNonNull(initiatorOffer, "initiatorOffer");
        this.partnerOffer = Objects.requireNonNull(partnerOffer, "partnerOffer");
        this.initiatorConfirmed = initiatorConfirmed;
        this.partnerConfirmed = partnerConfirmed;
        this.state = Objects.requireNonNull(state, "state");
    }

    public static TradeSession open(TradeId id, PlayerRef initiator, PlayerRef partner) {
        Objects.requireNonNull(initiator, "initiator");
        Objects.requireNonNull(partner, "partner");
        if (initiator.equals(partner)) {
            throw new IllegalArgumentException("a player cannot trade with themselves");
        }
        return new TradeSession(
                id, initiator, partner, TradeOffer.empty(), TradeOffer.empty(), false, false, TradeState.OPEN);
    }

    public TradeSession withOffer(TradeSide side, TradeOffer offer) {
        Objects.requireNonNull(side, "side");
        Objects.requireNonNull(offer, "offer");
        requireActive("stake an offer on");
        TradeOffer nextInitiator = side == TradeSide.INITIATOR ? offer : initiatorOffer;
        TradeOffer nextPartner = side == TradeSide.PARTNER ? offer : partnerOffer;
        return new TradeSession(id, initiator, partner, nextInitiator, nextPartner, false, false, TradeState.OPEN);
    }

    public TradeSession confirm(TradeSide side) {
        Objects.requireNonNull(side, "side");
        requireState(TradeState.OPEN, "confirm");
        return withConfirmation(side, true, TradeState.OPEN);
    }

    public TradeSession unconfirm(TradeSide side) {
        Objects.requireNonNull(side, "side");
        requireActive("unconfirm");
        return withConfirmation(side, false, TradeState.OPEN);
    }

    public TradeSession ready() {
        requireState(TradeState.OPEN, "arm");
        if (!bothConfirmed()) {
            throw new IllegalTradeTransitionException("both sides must confirm before a trade can be armed");
        }
        return new TradeSession(id, initiator, partner, initiatorOffer, partnerOffer, true, true, TradeState.READY);
    }

    public TradeSession commit() {
        requireState(TradeState.READY, "commit");
        return new TradeSession(id, initiator, partner, initiatorOffer, partnerOffer, true, true, TradeState.COMMITTED);
    }

    public TradeSession cancel() {
        requireActive("cancel");
        return new TradeSession(
                id,
                initiator,
                partner,
                initiatorOffer,
                partnerOffer,
                initiatorConfirmed,
                partnerConfirmed,
                TradeState.CANCELLED);
    }

    public TradeId id() {
        return id;
    }

    public TradeState state() {
        return state;
    }

    public PlayerRef participant(TradeSide side) {
        Objects.requireNonNull(side, "side");
        return side == TradeSide.INITIATOR ? initiator : partner;
    }

    public TradeOffer offer(TradeSide side) {
        Objects.requireNonNull(side, "side");
        return side == TradeSide.INITIATOR ? initiatorOffer : partnerOffer;
    }

    public boolean confirmed(TradeSide side) {
        Objects.requireNonNull(side, "side");
        return side == TradeSide.INITIATOR ? initiatorConfirmed : partnerConfirmed;
    }

    public boolean bothConfirmed() {
        return initiatorConfirmed && partnerConfirmed;
    }

    public boolean isReady() {
        return state == TradeState.READY;
    }

    public Optional<TradeSide> sideOf(PlayerRef player) {
        Objects.requireNonNull(player, "player");
        if (initiator.equals(player)) {
            return Optional.of(TradeSide.INITIATOR);
        }
        if (partner.equals(player)) {
            return Optional.of(TradeSide.PARTNER);
        }
        return Optional.empty();
    }

    private TradeSession withConfirmation(TradeSide side, boolean value, TradeState nextState) {
        boolean nextInitiator = side == TradeSide.INITIATOR ? value : initiatorConfirmed;
        boolean nextPartner = side == TradeSide.PARTNER ? value : partnerConfirmed;
        return new TradeSession(
                id, initiator, partner, initiatorOffer, partnerOffer, nextInitiator, nextPartner, nextState);
    }

    private void requireActive(String action) {
        if (state.isTerminal()) {
            throw new IllegalTradeTransitionException("cannot " + action + " a " + state + " trade");
        }
    }

    private void requireState(TradeState required, String action) {
        if (state != required) {
            throw new IllegalTradeTransitionException(
                    "cannot " + action + " a trade in state " + state + " (requires " + required + ")");
        }
    }
}
