package com.uxplima.uxmessentials.economy.application;

import java.time.Clock;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.random.RandomGenerator;

import com.uxplima.uxmessentials.economy.application.port.BankRepository;
import com.uxplima.uxmessentials.economy.application.port.TransactionHistory;
import com.uxplima.uxmessentials.economy.domain.BankError;
import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.economy.domain.EconomyReason;
import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.economy.domain.SharedBank;
import com.uxplima.uxmessentials.economy.domain.SharedBank.BankAction;
import com.uxplima.uxmessentials.economy.domain.SharedBank.BankMember;
import com.uxplima.uxmessentials.economy.domain.SharedBank.BankRole;
import com.uxplima.uxmessentials.economy.domain.event.BankDeposited;
import com.uxplima.uxmessentials.economy.domain.event.BankWithdrawn;
import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;

public final class BankService {

    private static final char[] ID_ALPHABET =
            "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789".toCharArray();

    private static final int ID_LENGTH = 8;

    private static final int MAX_ID_ATTEMPTS = 5;

    private final BankRepository bankRepository;
    private final TransactionHistory history;
    private final DomainEventPublisher events;
    private final Clock clock;
    private final RandomGenerator rng;
    private final boolean nativeLedger;

    public BankService(
            BankRepository bankRepository,
            TransactionHistory history,
            DomainEventPublisher events,
            Clock clock,
            RandomGenerator rng,
            boolean nativeLedger) {
        this.bankRepository = Objects.requireNonNull(bankRepository, "bankRepository");
        this.history = Objects.requireNonNull(history, "history");
        this.events = Objects.requireNonNull(events, "events");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.rng = Objects.requireNonNull(rng, "rng");
        this.nativeLedger = nativeLedger;
    }

    public Result<SharedBank, BankError> createBank(String name, Currency currency, PlayerRef creator) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(currency, "currency");
        Objects.requireNonNull(creator, "creator");
        String trimmed = name.strip();
        if (trimmed.isEmpty() || trimmed.length() > SharedBank.MAX_NAME_LENGTH) {
            return Result.err(BankError.NAME_INVALID);
        }
        Optional<String> id = freshId();
        if (id.isEmpty()) {
            return Result.err(BankError.ID_TAKEN);
        }
        List<BankMember> members = List.of(new BankMember(creator, BankRole.LEADER));
        SharedBank bank = new SharedBank(id.get(), trimmed, Money.zero(currency), creator, members, clock.millis());
        bankRepository.save(bank);
        return Result.ok(bank);
    }

    private Optional<String> freshId() {
        for (int attempt = 0; attempt < MAX_ID_ATTEMPTS; attempt++) {
            String candidate = randomId();
            if (bankRepository.findById(candidate).isEmpty()) {
                return Optional.of(candidate);
            }
        }
        return Optional.empty();
    }

    private String randomId() {
        StringBuilder out = new StringBuilder(ID_LENGTH);
        for (int i = 0; i < ID_LENGTH; i++) {
            out.append(ID_ALPHABET[rng.nextInt(ID_ALPHABET.length)]);
        }
        return out.toString();
    }

    public Result<Unit, BankError> deposit(PlayerRef player, String bankId, Money amount) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(bankId, "bankId");
        Objects.requireNonNull(amount, "amount");
        if (!nativeLedger) {
            return Result.err(BankError.PROVIDER_UNSUPPORTED);
        }

        Optional<SharedBank> found = bankRepository.findById(bankId);
        if (found.isEmpty()) {
            return Result.err(BankError.NOT_FOUND);
        }
        SharedBank bank = found.get();
        if (!bank.hasPermission(player, BankAction.DEPOSIT)) {
            return Result.err(BankError.NO_PERMISSION);
        }

        Result<Unit, BankError> moved = bankRepository.deposit(bankId, player, amount);
        if (moved.isErr()) {
            return Result.err(moved.errorOrThrow());
        }
        history.recordTransfer(player.uuid().toString(), bankId, amount, EconomyReason.BANK_DEPOSIT, clock.millis());
        events.publish(new BankDeposited(bankId, player, amount, bank.balance().plus(amount)));
        return Result.ok();
    }

    public Result<Unit, BankError> withdraw(PlayerRef player, String bankId, Money amount) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(bankId, "bankId");
        Objects.requireNonNull(amount, "amount");
        if (!nativeLedger) {
            return Result.err(BankError.PROVIDER_UNSUPPORTED);
        }

        Optional<SharedBank> found = bankRepository.findById(bankId);
        if (found.isEmpty()) {
            return Result.err(BankError.NOT_FOUND);
        }
        SharedBank bank = found.get();
        if (!bank.hasPermission(player, BankAction.WITHDRAW)) {
            return Result.err(BankError.NO_PERMISSION);
        }

        Result<Unit, BankError> moved = bankRepository.withdraw(bankId, player, amount);
        if (moved.isErr()) {
            return Result.err(moved.errorOrThrow());
        }
        history.recordTransfer(bankId, player.uuid().toString(), amount, EconomyReason.BANK_WITHDRAW, clock.millis());
        events.publish(new BankWithdrawn(bankId, player, amount, bank.balance().minus(amount)));
        return Result.ok();
    }

    public Result<Unit, BankError> addMember(PlayerRef actor, String bankId, PlayerRef target, BankRole role) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(bankId, "bankId");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(role, "role");

        Optional<SharedBank> found = bankRepository.findById(bankId);
        if (found.isEmpty()) {
            return Result.err(BankError.NOT_FOUND);
        }
        SharedBank bank = found.get();
        if (!bank.hasPermission(actor, BankAction.ADD_MEMBER)) {
            return Result.err(BankError.NO_PERMISSION);
        }
        if (bank.isMember(target)) {
            return Result.err(BankError.ALREADY_MEMBER);
        }
        bankRepository.save(bank.withMember(new BankMember(target, role)));
        return Result.ok();
    }

    public Result<Unit, BankError> removeMember(PlayerRef actor, String bankId, PlayerRef target) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(bankId, "bankId");
        Objects.requireNonNull(target, "target");

        Optional<SharedBank> found = bankRepository.findById(bankId);
        if (found.isEmpty()) {
            return Result.err(BankError.NOT_FOUND);
        }
        SharedBank bank = found.get();
        if (!bank.hasPermission(actor, BankAction.REMOVE_MEMBER)) {
            return Result.err(BankError.NO_PERMISSION);
        }
        if (!bank.isMember(target)) {
            return Result.err(BankError.NOT_MEMBER);
        }
        boolean targetIsLeader = bank.members().stream()
                .anyMatch(m -> m.player().uuid().equals(target.uuid()) && m.role() == BankRole.LEADER);
        if (targetIsLeader) {
            return Result.err(BankError.CANNOT_REMOVE_LEADER);
        }
        bankRepository.save(bank.withoutMember(target));
        return Result.ok();
    }

    public List<String> getBankIdsForPlayer(PlayerRef player) {
        Objects.requireNonNull(player, "player");
        return bankRepository.findBankIdsForPlayer(player.uuid());
    }

    public Optional<SharedBank> getBank(String id) {
        Objects.requireNonNull(id, "id");
        return bankRepository.findById(id);
    }
}
