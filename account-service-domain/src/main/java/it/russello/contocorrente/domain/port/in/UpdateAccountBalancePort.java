package it.russello.contocorrente.domain.port.in;

import java.math.BigDecimal;

public interface UpdateAccountBalancePort {

    void updateBalance(Long accountId, BigDecimal amount);
}
