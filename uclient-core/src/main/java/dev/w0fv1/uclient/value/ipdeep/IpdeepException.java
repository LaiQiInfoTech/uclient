package dev.w0fv1.uclient.value.ipdeep;

public final class IpdeepException extends RuntimeException {
    private final String code;

    public IpdeepException(String code, String message) {
        super(message);
        this.code = code;
    }

    public IpdeepException(String code, String message, Throwable cause) {
        super(message, cause);
        this.code = code;
    }

    public String getCode() {
        return code;
    }

    public boolean isDefinitivePurchaseRejection() {
        return definitivePurchaseRejection(code);
    }

    public static boolean definitivePurchaseRejection(String code) {
        return switch (code) {
            case "IPDEEP_10001", "IPDEEP_10004", "IPDEEP_10006", "IPDEEP_10008",
                 "IPDEEP_40007", "IPDEEP_401", "IPDEEP_20001" -> true;
            default -> false;
        };
    }

    public static IpdeepException FormatChanged() {
        return new IpdeepException("UPSTREAM_FORMAT_CHANGED", "IPDeep 响应或加密格式无效");
    }

    public static IpdeepException outcomeUnknown(Throwable cause) {
        return new IpdeepException("OUTCOME_UNKNOWN", "IPDeep 购买结果无法确认，只能通过业务单号对账", cause);
    }
}
