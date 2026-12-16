package it.russello.contocorrente.adapter.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TransactionResponse(
        Long id,
        TransactionType type,
        BigDecimal amount,
        LocalDateTime occurredAt,
        Long sourceAccountId,
        Long destinationAccountId
) {
}