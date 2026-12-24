package cn.firco.uclient.value;

public enum AgentPermission {
    READ_ONLY,
    READ_WRITE;

    public boolean allowsWrite() {
        return this == READ_WRITE;
    }
}
