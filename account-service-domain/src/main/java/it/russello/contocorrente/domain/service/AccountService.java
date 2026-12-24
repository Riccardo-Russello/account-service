package it.russello.contocorrente.domain.service;

import it.russello.contocorrente.domain.model.AccountBalanceResponse;
import it.russello.contocorrente.domain.model.AccountPageQuery;
import it.russello.contocorrente.domain.model.AccountResponse;
import it.russello.contocorrente.domain.model.PageResponse;
import it.russello.contocorrente.domain.exception.ApiException;
import it.russello.contocorrente.domain.port.in.AccountPort;
import it.russello.contocorrente.domain.port.in.UpdateAccountBalancePort;
import it.russello.contocorrente.domain.port.out.AccountStore;
import it.russello.contocorrente.domain.port.out.CurrentPerson;
import it.russello.contocorrente.domain.port.out.PersonExistenceChecker;
import it.russello.contocorrente.domain.port.out.AccountTransactionChecker;

import java.math.BigDecimal;

import static it.russello.contocorrente.domain.exception.ApiException.Code.*;

public class AccountService implements AccountPort, UpdateAccountBalancePort {
    private final AccountStore accounts;
    private final CurrentPerson currentPerson;
    private final PersonExistenceChecker persons;
    private final AccountTransactionChecker transactions;

    public AccountService(AccountStore accounts,
                          CurrentPerson currentPerson,
                          PersonExistenceChecker persons,
                          AccountTransactionChecker transactions) {
        this.accounts = accounts;
        this.currentPerson = currentPerson;
        this.persons = persons;
        this.transactions = transactions;
    }

    @Override
    public AccountResponse create(Long personId, String accountNumber) {
        Long currentId = currentPerson.currentPersonId();
        Long ownerId = personId == null ? currentId : personId;

        if (!currentPerson.isAdmin() && !currentId.equals(ownerId)) {
            throw new ApiException(ACCESS_DENIED,
                    "Non ha i permessi per eseguire l'operazione");
        }

        if (!persons.personExists(ownerId)) {
            throw new ApiException(PERSON_NOT_FOUND,
                    "Persona non trovata");
        }

        if (accounts.existsByAccountNumber(accountNumber)) {
            throw duplicateAccountNumber();
        }

        return accounts.create(ownerId, accountNumber);
    }

    @Override
    public PageResponse<AccountResponse> findAll(
            AccountPageQuery query, Long personId) {

        Long ownerId = currentPerson.isAdmin()
                ? personId
                : currentPerson.currentPersonId();

        return accounts.findAll(query, ownerId);
    }

    @Override
    public AccountResponse findById(Long id) {
        return accounts.findById(id)
                .orElseThrow(this::accountNotFound);
    }

    @Override
    public AccountBalanceResponse getBalance(Long id) {
        AccountResponse account = findById(id);

        return new AccountBalanceResponse(
                account.id(),
                account.balance(),
                "€ (EUR)");
    }

    @Override
    public AccountResponse update(Long id, String accountNumber) {
        requireAccountForUpdate(id);

        if (accounts.existsByAccountNumberAndIdNot(accountNumber, id)) {
            throw duplicateAccountNumber();
        }

        return accounts.update(id, accountNumber);
    }

    @Override
    public void delete(Long id) {
        AccountResponse account = requireAccountForUpdate(id);

        if (account.balance().compareTo(BigDecimal.ZERO) != 0) {
            throw new ApiException(ACCOUNT_BALANCE_NOT_ZERO,
                    "Conto può essere eliminato solo con saldo 0");
        }

        if (transactions.hasTransactions(id)) {
            throw new ApiException(ACCOUNT_HAS_TRANSACTION,
                    "Il conto ha movimenti associati e non può essere eliminato");
        }

        accounts.delete(id);
    }

    @Override
    public void updateBalance(Long accountId, BigDecimal amount) {
        accounts.updateBalance(accountId, amount);
    }

    private AccountResponse requireAccountForUpdate(Long id) {
        return accounts.findByIdForUpdate(id)
                .orElseThrow(this::accountNotFound);
    }

    private ApiException accountNotFound() {
        return new ApiException(ACCOUNT_NOT_FOUND,
                "Conto non trovato");
    }

    private ApiException duplicateAccountNumber() {
        return new ApiException(ACCOUNT_NUMBER_ALREADY_EXISTS,
                "Numero di conto già utilizzato");
    }
}
