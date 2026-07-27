package dev.w0fv1.uclient.value;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static java.util.Objects.nonNull;

@Data
@ToString
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class IResponse<T> {

    public static final String WEB_SUCCESS_CODE = "1";
    public static final String WEB_FAIL_CODE = "-1";
    public static final String WEB_SUCCESS_MSG = "no error";

    private String code;
    private String msg;
    private T data;
    private boolean isf;
    private List<ResponseAttachment> att = new ArrayList<>();

    public IResponse(String webSuccessCode, String webSuccessMsg, T data, boolean b) {
        this.code = webSuccessCode;
        this.msg = webSuccessMsg;
        this.data = data;
        this.isf = b;
    }

    public IResponse(String webSuccessCode, String webSuccessMsg, T data, boolean b, List<ResponseAttachment> att) {
        this.code = webSuccessCode;
        this.msg = webSuccessMsg;
        this.data = data;
        this.isf = b;
        this.att = att;
    }

    public IResponse<T> withAtt(List<ResponseAttachment> att) {
        if (att == null || att.isEmpty()) {
            return this;
        }
        List<ResponseAttachment> merged = new ArrayList<>();
        if (this.att != null) {
            merged.addAll(this.att);
        }
        merged.addAll(att);
        this.att = merged;
        return this;
    }

    public IResponse(Result<T> result) {
        this.code = result.getCode();
        this.msg = result.getMessage();
        this.data = result.getData();
        this.isf = result.isFailed();
    }

    public static <T> IResponse<T> fromResult(Result<T> result) {
        return new IResponse<>(result);
    }

    public static <T> IResponse<T> success(T data) {
        return new IResponse<>(WEB_SUCCESS_CODE, WEB_SUCCESS_MSG, data, false);
    }

    public static IResponse<Map<String, Object>> success(String key, Object value) {
        return new IResponse<>(WEB_SUCCESS_CODE, WEB_SUCCESS_MSG, Map.of(key, value), false);
    }

    public static <T> IResponse<T> success(T data, String message) {
        if (nonNull(message) && !message.isBlank()) {
            return new IResponse<>(WEB_SUCCESS_CODE, message, data, false);
        }
        return success(data);
    }

    public static <T> IResponse<T> successWithCode(T data, String code, String message) {
        return new IResponse<>(code, message, data, false);
    }

    public static <T> IResponse<T> fail(String code, String message) {
        return new IResponse<>(code, message, null, true);
    }

    public static <T> IResponse<T> fail(String code, String message, T data) {
        return new IResponse<>(code, message, data, true);
    }

    public static <T> IResponse<T> fail(String message) {
        return new IResponse<>("-1", message, null, true);
    }

    public static <T> IResponse<T> fail(Result<?> result) {
        return new IResponse<>(result.getCode(), result.getMessage(), null, true);
    }

    public static <T> IResponse<T> fail(Result<?> result, String message) {
        return new IResponse<>(result.getCode(), message, null, true);
    }

    public static IResponse<Void> success() {
        return new IResponse<>(WEB_SUCCESS_CODE, WEB_SUCCESS_MSG, null, false);
    }

    public static <T> IResponse<T> permissionDenied() {
        return fail("S9Nm!", "没有权限访问");
    }

    public boolean isFailed() {
        return this.isf;
    }

    public Result<T> toResult(String operation) {
        if (isFailed()) {
            return Result.fail(code, operation + "失败：" + msg);
        }
        return Result.success(data);
    }

    public Result<T> requireData(String operation) {
        Result<T> result = toResult(operation);
        if (result.isFailed()) {
            return result;
        }
        if (data == null) {
            return Result.fail(operation + "失败：响应数据为空");
        }
        return result;
    }

    public Result<T> dataOrElse(String operation, T defaultData) {
        Result<T> result = toResult(operation);
        if (result.isFailed() || data != null) {
            return result;
        }
        return Result.success(defaultData);
    }
}




