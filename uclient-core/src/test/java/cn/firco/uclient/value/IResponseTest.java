package cn.firco.uclient.value;

import cn.firco.base.Result;

import tools.jackson.databind.ObjectMapper;
import cn.firco.uclient.value.eunm.ResponseAttachmentType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IResponseTest {
    @Test
    void responseConversionsKeepOriginalExceptionInternally() {
        RuntimeException source = new IllegalStateException("original failure");
        IResponse<String> response = IResponse.failWithCause("HTTP_ERROR", "操作失败", source);
        org.junit.jupiter.api.Assertions.assertSame(source, response.requireData("读取用户").getCause());
        org.junit.jupiter.api.Assertions.assertSame(source, IResponse.fromResult(response.toResult("读取用户")).getCause());
        assertTrue(!new ObjectMapper().writeValueAsString(response).contains("cause"));
        assertTrue(!response.toString().contains("original failure"));
        IResponse<String> defaultFailure = IResponse.failWithCause("操作失败", source);
        assertEquals(IResponse.WEB_FAIL_CODE, defaultFailure.getCode());
        org.junit.jupiter.api.Assertions.assertSame(source, defaultFailure.getCause());
    }

    @Test
    void requireDataRejectsMissingData() {
        Result<String> result = IResponse.<String>success(null).requireData("读取用户");

        assertTrue(result.isFailed());
        assertEquals("INVALID_RESPONSE", result.getCode());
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

    @Test
    void serializesAccessTokenAsTypedAttachment() throws Exception {
        IResponse<String> response = IResponse.success("content")
                .withAtt(List.of(ResponseAttachment.accessToken("renewed-token")));

        String json = new ObjectMapper().writeValueAsString(response);

        assertTrue(json.contains("\"att\":[{\"type\":\"ACCESS_TOKEN\",\"value\":\"renewed-token\"}]"));
        assertEquals(ResponseAttachmentType.ACCESS_TOKEN, response.getAtt().getFirst().type());
    }

    @Test
    void mergesIntoAnImmutableAttachmentList() {
        IResponse<String> response = new IResponse<>(
                IResponse.WEB_SUCCESS_CODE,
                IResponse.WEB_SUCCESS_MSG,
                "content",
                false,
                List.of(ResponseAttachment.accessToken("first")));

        response.withAtt(List.of(ResponseAttachment.accessToken("second")));

        assertEquals(List.of(
                ResponseAttachment.accessToken("first"),
                ResponseAttachment.accessToken("second")), response.getAtt());
    }

    @Test
    void createsAnEventAttachmentForSiteNotifications() {
        ResponseAttachment attachment = ResponseAttachment.event("membership-updated");

        assertEquals(ResponseAttachmentType.EVENT, attachment.type());
        assertEquals("membership-updated", attachment.value());
    }
}
