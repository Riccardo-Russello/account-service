package it.russello.contocorrente.domain.model;

import java.util.List;

public record AccountPageQuery(
        int page,
        int size,
        List<Order> orders) {

    public record Order(
            String property,
            boolean ascending,
            boolean ignoreCase) {
    }
}
