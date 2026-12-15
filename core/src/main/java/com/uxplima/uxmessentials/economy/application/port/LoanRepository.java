package com.uxplima.uxmessentials.economy.application.port;

import java.util.List;
import java.util.Optional;

import com.uxplima.uxmessentials.economy.domain.Loan;
import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.economy.domain.TransferError;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;

public interface LoanRepository {

    Optional<Loan> findById(String id);

    List<Loan> findByDebtor(PlayerRef debtor);

    List<Loan> findAllActive();

    void save(Loan loan);

    void delete(String id);

    Result<Unit, TransferError> disburse(Loan loan);

    Result<Unit, TransferError> applyRepayment(PlayerRef debtor, Money paid, Loan updatedLoan, boolean fullyPaid);

    Loan.CreditScore getCreditScore(PlayerRef player);

    void saveCreditScore(Loan.CreditScore creditScore);
}
