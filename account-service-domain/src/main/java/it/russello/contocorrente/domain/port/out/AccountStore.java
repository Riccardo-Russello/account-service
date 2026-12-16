package it.russello.contocorrente.domain.port.out;

import it.russello.contocorrente.domain.model.AccountPageQuery;
import it.russello.contocorrente.domain.model.AccountResponse;
import it.russello.contocorrente.domain.model.PageResponse;

import java.math.BigDecimal;
import java.util.Optional;

public interface AccountStore {

    boolean existsByAccountNumber(String accountNumber);

    boolean existsByAccountNumberAndIdNot(String accountNumber, Long id);

    AccountResponse create(Long personId, String accountNumber);

    Optional<AccountResponse> findById(Long id);

    Optional<AccountResponse> findByIdForUpdate(Long id);

    PageResponse<AccountResponse> findAll(AccountPageQuery query, Long personId);

    AccountResponse update(Long id, String accountNumber);

    void delete(Long id);

    void updateBalance(Long accountId, BigDecimal amount);
}