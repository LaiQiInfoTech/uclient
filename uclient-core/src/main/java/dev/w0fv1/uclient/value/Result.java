package dev.w0fv1.uclient.value;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import dev.w0fv1.uclient.value.eunm.Status;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.io.Serializable;
import java.util.function.Function;

@Data
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class Result<T> implements Serializable {
    public T orThrow(java.util.function.BiFunction<String, String, ? extends RuntimeException> exception) {
        if (isFailed()) { throw exception.apply(code, message); }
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
        return new Result<>(result.code, result.message, true);
    }

    public Boolean isFailed() {
        return isFailed;
    }

    public Boolean isSuccess() {
        return !isFailed;
    }

    public <R> Result<R> toType() {
        return new Result<>(code, message, null, isFailed);
    }

    public <R> Result<R> map(Function<T, R> function) {
        return new Result<>(code, message, function.apply(data), isFailed);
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




