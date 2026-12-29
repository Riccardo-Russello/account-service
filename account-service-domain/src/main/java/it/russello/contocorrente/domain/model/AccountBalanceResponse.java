package it.russello.contocorrente.domain.model;

import java.math.BigDecimal;

public record AccountBalanceResponse(Long accountId,
                                     BigDecimal balance,
                                     String currency) {}
