package dev.w0fv1.uclient.value;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IResponseTest {
    @Test
    void requireDataRejectsMissingData() {
        Result<String> result = IResponse.<String>success(null).requireData("读取用户");

        assertTrue(result.isFailed());
        assertEquals("读取用户失败：响应数据为空", result.getMessage());
    }

    @Test
    void toResultAllowsSuccessfulEmptyResponse() {
        Result<Void> result = IResponse.success().toResult("发送邮件");

        assertTrue(result.isSuccess());
        assertNull(result.getData());
    }

    @Test
    void dataOrElseSuppliesCollectionDefault() {
        Result<List<String>> result = IResponse.<List<String>>success(null)
                .dataOrElse("读取邮箱", List.of());

        assertTrue(result.isSuccess());
        assertEquals(List.of(), result.getData());
    }

    @Test
    void conversionPreservesUserverFailure() {
        Result<String> result = IResponse.<String>fail("USER_DENIED", "拒绝访问")
                .requireData("读取用户");

        assertTrue(result.isFailed());
        assertEquals("USER_DENIED", result.getCode());
        assertEquals("读取用户失败：拒绝访问", result.getMessage());
    }
}
