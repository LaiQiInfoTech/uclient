package dev.w0fv1.uclient.value;

public enum AgentPermission {
    READ_ONLY,
    READ_WRITE;

    public boolean allowsWrite() {
        return this == READ_WRITE;
    }
}
