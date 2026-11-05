package dev.w0fv1.uclient.value.karvl;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.UUID;

public record KarvlServer(UUID service, String ipv4, String ipv6, String status, int progress,
                          String username,
                          @JsonProperty("vmpower") String power) {
    public record Summary(UUID service, String name, String specification, String region) {
    }

    public record Command(UUID service, String status) {
    }

    public record Credential(UUID service, String password) {
        @Override
        public String toString() {
            return "KarvlCredential[redacted]";
        }
    }

    public enum PowerAction {
        ON("vm_poweron"), OFF("vm_poweroff"), CYCLE("vm_powercycle");

        private final String command;

        PowerAction(String command) {
            this.command = command;
        }

        public String command() {
            return command;
        }
    }
}
