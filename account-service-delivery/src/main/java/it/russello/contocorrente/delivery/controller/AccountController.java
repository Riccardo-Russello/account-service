package it.russello.contocorrente.delivery.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.russello.contocorrente.delivery.dto.AccountCreateRequest;
import it.russello.contocorrente.delivery.dto.AccountUpdateRequest;
import it.russello.contocorrente.domain.model.AccountBalanceResponse;
import it.russello.contocorrente.domain.model.AccountPageQuery;
import it.russello.contocorrente.domain.model.AccountResponse;
import it.russello.contocorrente.domain.model.PageResponse;
import it.russello.contocorrente.domain.port.in.AccountPort;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.parameters.P;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Conti corrente", description = "Gestione dei conti corrente")
@RestController
@RequestMapping("/api/account")
@RequiredArgsConstructor
public class AccountController {
    private final AccountPort accountService;

    @Operation(summary = "Crea un conto corrente")
    @PostMapping
    public ResponseEntity<AccountResponse> create(
            @Valid @RequestBody AccountCreateRequest request) {
        AccountResponse response = accountService.create(
                request.personId(), request.accountNumber());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(response);
    }

    @Operation(summary = "Elenca i conti correnti con paginazione")
    @GetMapping
    @PreAuthorize("hasAnyRole('admin', 'user')")
    @Transactional(readOnly = true)
    public ResponseEntity<PageResponse<AccountResponse>> findAll(
            @ParameterObject
            @PageableDefault(page = 0, size = 10, sort = "id", direction = Sort.Direction.ASC)
            Pageable pageable,
            @RequestParam(name = "personId", required = false) Long personId
    ) {
        AccountPageQuery query = new AccountPageQuery(
                pageable.getPageNumber(),
                pageable.getPageSize(),
                pageable.getSort().stream()
                        .map(order -> new AccountPageQuery.Order(
                                order.getProperty(),
                                order.isAscending(),
                                order.isIgnoreCase()))
                        .toList());

        return ResponseEntity.ok(accountService.findAll(query, personId));
    }

    @Operation(summary = "Cerca un conto per ID")
    @GetMapping("/{id}")
    @PreAuthorize("""
            hasRole('admin') or
            (hasRole('user') and @accountSecurity.isOwner(#id, authentication))
            """)
    public ResponseEntity<AccountResponse> findById(
            @P("id") @PathVariable("id") Long id) {
        return ResponseEntity.ok(accountService.findById(id));
    }

    @Operation(summary = "Visualizza il saldo di  un conto")
    @GetMapping("/{id}/balance")
    @PreAuthorize("""
            hasRole('admin') or
            (hasRole('user') and @accountSecurity.isOwner(#id, authentication))
            """)
    public ResponseEntity<AccountBalanceResponse> getBalance(
            @P("id") @PathVariable("id") Long id) {
        return ResponseEntity.ok(accountService.getBalance(id));
    }

    @Operation(summary = "Aggiorna il numero di un conto corrente")
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('admin')")
    @Transactional
    public ResponseEntity<AccountResponse> update(
            @PathVariable("id") Long id,
            @Valid @RequestBody AccountUpdateRequest request) {
        return ResponseEntity.ok(accountService.update(id, request.accountNumber()));
    }

    @Operation(summary = "Elimina un conto corrente")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('admin')")
    @Transactional
    public ResponseEntity<Void> delete(
            @PathVariable("id") Long id) {
        accountService.delete(id);
        return ResponseEntity.noContent().build();
    }

}
