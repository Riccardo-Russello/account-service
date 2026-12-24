package it.russello.contocorrente.domain.port.out;

public interface AccountTransactionChecker {

    boolean hasTransactions(Long id);
}
