package it.russello.contocorrente.domain.exception;

public class ApiException extends RuntimeException {

    public enum Code {
        PERSON_NOT_FOUND,
        ACCOUNT_NOT_FOUND,
        ACCOUNT_NUMBER_ALREADY_EXISTS,
        ACCOUNT_BALANCE_NOT_ZERO,
        ACCOUNT_HAS_TRANSACTION,
        ACCESS_DENIED,
        UPSTREAM_UNAVAILABLE
    }

    private final Code code;

    public ApiException(Code code, String message) {
        super(message);
        this.code = code;
    }

    public Code getCode() {
        return code;
    }
}
