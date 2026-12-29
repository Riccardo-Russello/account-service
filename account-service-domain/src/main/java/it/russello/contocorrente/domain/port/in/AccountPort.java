package it.russello.contocorrente.domain.port.in;

import it.russello.contocorrente.domain.model.AccountBalanceResponse;
import it.russello.contocorrente.domain.model.AccountPageQuery;
import it.russello.contocorrente.domain.model.AccountResponse;
import it.russello.contocorrente.domain.model.PageResponse;

public interface AccountPort {

    AccountResponse create(Long personId, String accountNumber);

    PageResponse<AccountResponse> findAll(AccountPageQuery query, Long personId);

    AccountResponse findById(Long id);

    AccountBalanceResponse getBalance(Long id);

    AccountResponse update(Long id, String accountNumber);

    void delete(Long id);
}
