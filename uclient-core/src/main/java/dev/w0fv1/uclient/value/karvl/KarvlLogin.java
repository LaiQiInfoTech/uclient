package dev.w0fv1.uclient.value.karvl;

public record KarvlLogin(@jakarta.validation.constraints.NotBlank String email, @jakarta.validation.constraints.NotBlank String password) {
    @Override
    public String toString() {
        return "KarvlLogin[redacted]";
    }
}
