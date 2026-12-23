package it.russello.contocorrente.delivery.config;

import it.russello.contocorrente.domain.port.out.AccountStore;
import it.russello.contocorrente.domain.port.out.CurrentPerson;
import it.russello.contocorrente.domain.port.out.PersonExistenceChecker;
import it.russello.contocorrente.domain.port.out.AccountTransactionChecker;
import it.russello.contocorrente.domain.service.AccountService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class UseCaseConfiguration {

    @Bean
    public AccountService accountService(
            AccountStore accounts,
            CurrentPerson currentPerson,
            PersonExistenceChecker persons,
            AccountTransactionChecker transactions) {

        return new AccountService(
                accounts, currentPerson, persons, transactions);
    }
}