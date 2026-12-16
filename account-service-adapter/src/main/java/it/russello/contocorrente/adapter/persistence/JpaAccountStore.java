package it.russello.contocorrente.adapter.persistence;

import it.russello.contocorrente.adapter.entity.Account;
import it.russello.contocorrente.adapter.entity.Person;
import it.russello.contocorrente.adapter.repository.AccountRepository;
import it.russello.contocorrente.adapter.repository.PersonRepository;
import it.russello.contocorrente.domain.model.AccountPageQuery;
import it.russello.contocorrente.domain.model.AccountResponse;
import it.russello.contocorrente.domain.model.PageResponse;
import it.russello.contocorrente.domain.port.out.AccountStore;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class JpaAccountStore implements AccountStore {

    private final AccountRepository accountRepository;
    private final PersonRepository personRepository;
    private final JdbcTemplate jdbc;

    @Override
    public boolean existsByAccountNumber(String accountNumber) {
        return accountRepository.existsByAccountNumber(accountNumber);
    }

    @Override
    public boolean existsByAccountNumberAndIdNot(
            String accountNumber, Long id) {
        return accountRepository.existsByAccountNumberAndIdNot(
                accountNumber, id);
    }

    @Override
    public AccountResponse create(Long personId, String accountNumber) {
        Person person = personRepository.getReferenceById(personId);
        Account account = new Account(person, accountNumber);

        return toResponse(accountRepository.saveAndFlush(account));
    }

    @Override
    public Optional<AccountResponse> findById(Long id) {
        return accountRepository.findById(id)
                .map(JpaAccountStore::toResponse);
    }

    @Override
    public Optional<AccountResponse> findByIdForUpdate(Long id) {
        return accountRepository.findByIdForUpdate(id)
                .map(JpaAccountStore::toResponse);
    }

    @Override
    public PageResponse<AccountResponse> findAll(
            AccountPageQuery query, Long personId) {

        Sort sort = Sort.by(query.orders().stream()
                .map(order -> {
                    Sort.Order result = order.ascending()
                            ? Sort.Order.asc(order.property())
                            : Sort.Order.desc(order.property());

                    return order.ignoreCase()
                            ? result.ignoreCase()
                            : result;
                })
                .toList());

        PageRequest pageable = PageRequest.of(
                query.page(), query.size(), sort);

        Page<Account> accounts = personId == null
                ? accountRepository.findAll(pageable)
                : accountRepository.findByPerson_Id(personId, pageable);

        return new PageResponse<>(
                accounts.getContent().stream()
                        .map(JpaAccountStore::toResponse)
                        .toList(),
                accounts.getNumber(),
                accounts.getSize(),
                accounts.getTotalElements(),
                accounts.getTotalPages());
    }

    @Override
    public AccountResponse update(Long id, String accountNumber) {
        Account account = accountRepository.getReferenceById(id);
        account.setAccountNumber(accountNumber);

        return toResponse(accountRepository.saveAndFlush(account));
    }

    @Override
    public void delete(Long id) {
        Account account = accountRepository.getReferenceById(id);
        accountRepository.delete(account);
        accountRepository.flush();
    }

    @Override
    public void updateBalance(Long accountId, BigDecimal amount) {
        jdbc.update(
                "UPDATE account SET balance = balance + ? WHERE id = ?",
                amount, accountId);
    }

    private static AccountResponse toResponse(Account account) {
        return new AccountResponse(
                account.getId(),
                account.getPerson().getId(),
                account.getAccountNumber(),
                account.getOpenedAt(),
                account.getBalance());
    }
}
