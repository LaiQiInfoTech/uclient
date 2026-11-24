package dev.w0fv1.uclient;

public final class UserverException extends RuntimeException {
    private final String code;

    public UserverException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
