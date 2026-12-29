package it.russello.contocorrente.adapter.model;

import java.time.LocalDate;

public record PersonResponse(
        Long id,
        String firstName,
        String lastName,
        LocalDate dateOfBirth
) {
}