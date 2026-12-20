package dev.w0fv1.uclient.value;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import dev.w0fv1.uclient.value.eunm.Status;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import lombok.Data;

import java.io.Serializable;
import java.util.function.Function;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class Result<T> implements Serializable {
    public T orThrow(java.util.function.BiFunction<String, String, ? extends RuntimeException> exception) {
        if (isFailed()) {
            RuntimeException failure = exception.apply(code, message);
            if (cause != null && failure != cause) {
                if (failure.getCause() == null) {
                    try {
                        failure.initCause(cause);
                    } catch (IllegalStateException initialized) {
                        failure.addSuppressed(cause);
                    }
                } else if (failure.getCause() != cause) {
                    failure.addSuppressed(cause);
                }
            }
            throw failure;
        }
        return data;
    }

    public Result() {
        this.isFailed = false;
    }

    public Result(String code, String message, Boolean isFailed) {
        this.code = code;
        this.message = message;
        this.isFailed = isFailed;
    }

    public Result(String code, String message, T data, Boolean isFailed) {
        this.code = code;
        this.message = message;
        this.data = data;
        this.isFailed = isFailed;
    }

    private Result(String code, String message, T data, Boolean isFailed, Throwable cause) {
        this(code, message, data, isFailed);
        this.cause = cause;
    }

    @JsonIgnore
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private transient Throwable cause;

    private String code;
    private String message;
    private T data;
    private Boolean isFailed;

    public static <T> Result<T> success(T data) {
        return new Result<>("1", "no error", data, false);
    }

    public static <T> Result<T> success(T data, String message) {
        return new Result<>("1", message, data, false);
    }

    public static <T> Result<T> success() {
        return new Result<>("1", "no error", null, false);
    }

    public static Result<Void> successMessage(String message) {
        return new Result<>("1", message, null, false);
    }

    public static <T> Result<T> exception(Status status) {
        String message = switch (status) {
            case PREVIEW -> "操作失败：该数据状态非正常";
            case NORMAL -> "操作失败：数据处于正常工作状态，无法执行此操作";
            case HIDDEN -> "操作失败：该数据状态非正常";
            case BANNED -> "操作失败：数据已被封禁，无法执行此操作";
            case DELETED -> "操作失败：数据已删除，无法执行此操作";
        };
        return new Result<>("-1", message, null, true);
    }

    public static <T> Result<T> fail(String code, String message) {
        return new Result<>(code, message, true);
    }

    public static <T> Result<T> fail(String code, String message, T data) {
        return new Result<>(code, message, data, true);
    }

    public static <T> Result<T> fail(String message, T data) {
        return new Result<>("-1", message, data, true);
    }

    public static <T> Result<T> fail(String message) {
        return new Result<>("-1", message, true);
    }

    public static <T> Result<T> failWithCause(String message, Throwable cause) {
        return failWithCause("-1", message, cause);
    }

    public static <T> Result<T> failWithCause(String code, String message, Throwable cause) {
        return new Result<>(code, message, null, true, cause);
    }

    public static <T> Result<T> accessDenied() {
        return new Result<>("-1", "没有权限", true);
    }

    public static <T> Result<T> notFound() {
        return new Result<>("-1", "没有找到资源", true);
    }

    public static <T> Result<T> notFound(String target) {
        return new Result<>("-1", "没有找到" + target + "资源", true);
    }

    public static <T> Result<T> fail(Result<?> result) {
        return new Result<>(result.code, result.message, null, true, result.cause);
    }

    public Boolean isFailed() {
        return isFailed;
    }

    public Boolean isSuccess() {
        return !isFailed;
    }

    public <R> Result<R> toType() {
        return new Result<>(code, message, null, isFailed, cause);
    }

    public <R> Result<R> map(Function<T, R> function) {
        if (isFailed() && data == null) return toType();
        return new Result<>(code, message, function.apply(data), isFailed, cause);
    }

    public Result<T> appendMessage(String message) {
        if (message == null || message.isBlank()) {
            return this;
        }
        if (this.message == null || this.message.isBlank() || this.message.equals("no error")) {
            this.message = message;
            return this;
        }
        this.message = this.message + "\n" + message;
        return this;
    }
}




