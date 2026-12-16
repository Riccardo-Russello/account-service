package it.russello.contocorrente.domain.port.out;

public interface PersonExistenceChecker {

    boolean personExists(Long id);
}
