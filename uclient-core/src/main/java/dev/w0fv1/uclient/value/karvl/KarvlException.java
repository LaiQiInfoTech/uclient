package dev.w0fv1.uclient.value.karvl;

public final class KarvlException extends RuntimeException {
    private final String code;

    public KarvlException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }

    public KarvlException(String code, String message, Throwable cause) {
        super(message, cause);
        this.code = code;
    }

    public static KarvlException FormatChanged() {
        return new KarvlException("UPSTREAM_FORMAT_CHANGED", "Karvl 响应格式不符合已验证的接口契约");
    }

    public static KarvlException FormatChanged(Throwable cause) {
        return new KarvlException("UPSTREAM_FORMAT_CHANGED", "Karvl 响应格式不符合已验证的接口契约", cause);
    }

    public static KarvlException OutcomeUnknown(Throwable cause) {
        return new KarvlException("OUTCOME_UNKNOWN", "Karvl 操作结果未知，请查询服务器列表和状态确认，禁止直接重试创建请求", cause);
    }

    public static KarvlException OutcomeUnknown() {
        return new KarvlException("OUTCOME_UNKNOWN", "Karvl 操作结果未知，请查询服务器列表和状态确认，禁止直接重试创建请求");
    }
}
