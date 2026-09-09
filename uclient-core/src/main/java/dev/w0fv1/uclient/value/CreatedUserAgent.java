package dev.w0fv1.uclient.value;

public record CreatedUserAgent(UserAgentData agent, String secret) {
    @Override
    public String toString() {
        return "CreatedUserAgent[agent=" + agent + "]";
    }
}
