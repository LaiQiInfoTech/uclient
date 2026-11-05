package dev.w0fv1.uclient.value.karvl;

import java.util.UUID;
import jakarta.validation.constraints.NotNull;

public record KarvlPowerCommand(@NotNull UUID service, @NotNull KarvlServer.PowerAction action) {}
