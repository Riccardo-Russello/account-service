package it.russello.contocorrente.delivery.controller;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.jayway.jsonpath.JsonPath;
import it.russello.contocorrente.adapter.entity.Account;
import it.russello.contocorrente.adapter.entity.Person;
import it.russello.contocorrente.adapter.repository.AccountRepository;
import it.russello.contocorrente.adapter.repository.PersonRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.wiremock.spring.ConfigureWireMock;
import org.wiremock.spring.EnableWireMock;
import org.wiremock.spring.InjectWireMock;

import java.math.BigDecimal;
import java.time.LocalDate;

import static it.russello.contocorrente.delivery.support.TestJwt.admin;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@EnableWireMock(@ConfigureWireMock(
        baseUrlProperties = {
                "clients.user.base-url",
                "clients.transaction.base-url"
        },
        filesUnderClasspath = "wiremock"
))
@AutoConfigureMockMvc
@Transactional
public class AccountControllerIT {
    @Autowired
    private MockMvc mockMvc;
    @InjectWireMock
    private WireMockServer wireMock;
    @Autowired
    private AccountRepository accountRepository;
    @Autowired
    private PersonRepository personRepository;
    @Autowired
    private EntityManager entityManager;

    private Person person;

    @BeforeEach
    void setUp() {
        person = new Person("Mario", "Rossi", LocalDate.of(1990, 5, 15));
        person.setUsername("mario.rossi");
        person.setPassword("passwmario");
        personRepository.saveAndFlush(person);
    }

    @Test
    void createAccount() throws Exception {
        long counterBefore = accountRepository.count();
        var response = mockMvc.perform(post("/api/account").with(admin(person.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "personId" : %d,
                                    "accountNumber" : "ACC-001"
                                }
                                """.formatted(person.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.personId").value(person.getId()))
                .andExpect(jsonPath("$.accountNumber").value("ACC-001"))
                .andExpect(jsonPath("$.openedAt").isNotEmpty())
                .andExpect(jsonPath("$.balance").value(0.0))
                .andReturn();
        entityManager.flush();
        entityManager.clear();

        Number id = JsonPath.read(response.getResponse().getContentAsString(), "$.id");
        Account saved = accountRepository.findById(id.longValue()).orElseThrow();
        assertEquals(counterBefore + 1, accountRepository.count());
        assertEquals(person.getId(), saved.getPerson().getId());
        assertEquals("ACC-001", saved.getAccountNumber());
        assertNotNull(saved.getOpenedAt());
        assertEquals(0, saved.getBalance().compareTo(BigDecimal.ZERO));
    }

    @Test
    void createAccountForMissingPerson() throws Exception {
        long before = accountRepository.count();
        mockMvc.perform(post("/api/account")
                        .with(admin(person.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "personId":%d,
                                  "accountNumber":"MISSING-PERSON"
                                }
                                """.formatted(Long.MAX_VALUE)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PERSON_NOT_FOUND"));
        assertEquals(before, accountRepository.count());
    }

    @ParameterizedTest
    @ValueSource(strings = {"POST", "PUT"})
    void duplicateAccountNumberIsRejected(String method) throws Exception {
        accountRepository.saveAndFlush(new Account(person, "TAKEN"));
        Account editable = accountRepository.saveAndFlush(
                new Account(person, "ORIGINAL"));
        long before = accountRepository.count();
        var request = method.equals("POST")
                ? post("/api/account")
                : put("/api/account/{id}", editable.getId());
        mockMvc.perform(request
                        .with(admin(person.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"accountNumber":"TAKEN"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code")
                        .value("ACCOUNT_NUMBER_ALREADY_EXISTS"));
        entityManager.clear();
        assertEquals(before, accountRepository.count());
        assertEquals("ORIGINAL",
                accountRepository.findById(editable.getId())
                        .orElseThrow().getAccountNumber());
    }

    @Test
    void findAllAccounts() throws Exception {
        Account account = accountRepository.saveAndFlush(new Account(person, "ACC-001"));
        entityManager.clear();
        mockMvc.perform(get("/api/account").with(admin(person.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(account.getId()))
                .andExpect(jsonPath("$.content[0].personId").value(person.getId()))
                .andExpect(jsonPath("$.content[0].accountNumber").value("ACC-001"))
                .andExpect(jsonPath("$.content[0].openedAt").isNotEmpty())
                .andExpect(jsonPath("$.content[0].balance").value(0.0))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1));
    }

    @Test
    void findAllPaginatesAndSortsAccounts() throws Exception {
        accountRepository.saveAndFlush(new Account(person, "ACC-001"));
        accountRepository.saveAndFlush(new Account(person, "ACC-002"));
        accountRepository.saveAndFlush(new Account(person, "ACC-003"));
        entityManager.clear();
        mockMvc.perform(get("/api/account")
                        .with(admin(person.getId()))
                        .param("page", "1")
                        .param("size", "1")
                        .param("sort", "accountNumber,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].accountNumber").value("ACC-002"))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(3));
        mockMvc.perform(get("/api/account")
                        .with(admin(person.getId()))
                        .param("page", "3")
                        .param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.page").value(3))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(3));
    }

    @Test
    void findAccountById() throws Exception {
        Account account = accountRepository.saveAndFlush(new Account(person, "ACC-001"));
        entityManager.clear();
        mockMvc.perform(get("/api/account/{id}", account.getId()).with(admin(person.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(account.getId()))
                .andExpect(jsonPath("$.personId").value(person.getId()))
                .andExpect(jsonPath("$.accountNumber").value("ACC-001"))
                .andExpect(jsonPath("$.openedAt").isNotEmpty())
                .andExpect(jsonPath("$.balance").value(0.0));
    }

    @Test
    void getAccountBalance() throws Exception {
        Account account = new Account(person, "ACC-001");
        account.setBalance(new BigDecimal("125.50"));
        accountRepository.saveAndFlush(account);
        entityManager.clear();
        mockMvc.perform(get("/api/account/{id}/balance", account.getId()).with(admin(person.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountId").value(account.getId()))
                .andExpect(jsonPath("$.balance").value(125.50))
                .andExpect(jsonPath("$.currency").value("€ (EUR)"));
    }

    @Test
    void updateAccount() throws Exception {
        Account account = accountRepository.saveAndFlush(new Account(person, "ACC-001"));
        Long id = account.getId();
        long counterBefore = accountRepository.count();
        entityManager.clear();
        mockMvc.perform(put("/api/account/{id}", id).with(admin(person.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "accountNumber": "ACC-002"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.personId").value(person.getId()))
                .andExpect(jsonPath("$.accountNumber").value("ACC-002"))
                .andExpect(jsonPath("$.balance").value(0.0));
        entityManager.flush();
        entityManager.clear();
        Account updated = accountRepository.findById(id).orElseThrow();
        assertEquals(counterBefore, accountRepository.count());
        assertEquals("ACC-002", updated.getAccountNumber());
        assertEquals(person.getId(), updated.getPerson().getId());
        assertEquals(account.getOpenedAt(), updated.getOpenedAt());
        assertEquals(0, updated.getBalance().compareTo(account.getBalance()));
    }

    @Test
    void deleteAccount() throws Exception {
        Account account = accountRepository.saveAndFlush(new Account(person, "ACC-001"));
        Long id = account.getId();
        long counterBefore = accountRepository.count();
        entityManager.clear();

        mockMvc.perform(delete("/api/account/{id}", id).with(admin(person.getId())))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
        entityManager.flush();
        entityManager.clear();
        assertFalse(accountRepository.existsById(id));
        assertEquals(counterBefore - 1, accountRepository.count());
        assertTrue(personRepository.existsById(person.getId()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"GET", "BALANCE", "PUT", "DELETE"})
    void missingAccountReturnsNotFound(String operation) throws Exception {
        var request = switch (operation) {
            case "GET" -> get("/api/account/{id}", Long.MAX_VALUE);
            case "BALANCE" -> get("/api/account/{id}/balance", Long.MAX_VALUE);
            case "PUT" -> put("/api/account/{id}", Long.MAX_VALUE)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            {"accountNumber":"UPDATED"}
                            """);
            case "DELETE" -> delete("/api/account/{id}", Long.MAX_VALUE);
            default -> throw new IllegalArgumentException(operation);
        };
        long before = accountRepository.count();
        mockMvc.perform(request.with(admin(person.getId())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ACCOUNT_NOT_FOUND"));
        assertEquals(before, accountRepository.count());
    }

    @Test
    void accountWithBalanceCannotBeDeleted() throws Exception {
        Account account = new Account(person, "NONZERO");
        account.setBalance(new BigDecimal("10.00"));
        accountRepository.saveAndFlush(account);
        mockMvc.perform(delete("/api/account/{id}", account.getId())
                        .with(admin(person.getId())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ACCOUNT_BALANCE_NOT_ZERO"));
        entityManager.clear();
        Account unchanged = accountRepository.findById(account.getId()).orElseThrow();
        assertEquals(0, new BigDecimal("10.00").compareTo(unchanged.getBalance()));
    }


    @Test
    void accountWithTransactionsCannotBeDeleted() throws Exception {
        Account account = accountRepository.saveAndFlush(new Account(person, "WITH-MOVEMENTS"));
        wireMock.setScenarioState("account-transactions", "WithTransactions");

        mockMvc.perform(delete("/api/account/{id}", account.getId())
                        .with(admin(person.getId())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ACCOUNT_HAS_TRANSACTION"));

        entityManager.clear();
        assertTrue(accountRepository.existsById(account.getId()));
    }

    @AfterEach
    void resetTransactionScenario() {
        wireMock.resetScenario("account-transactions");
    }
}
