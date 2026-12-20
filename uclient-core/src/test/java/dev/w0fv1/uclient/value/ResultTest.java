package dev.w0fv1.uclient.value;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.*;

class ResultTest {
    @Test
    void failureConversionsPreserveOriginalException() {
        RuntimeException source = new IllegalStateException("original failure");
        Result<String> failed = Result.failWithCause("UPSTREAM_FAILED", "操作失败", source);

        assertSame(source, failed.getCause());
        assertSame(source, Result.fail(failed).getCause());
        assertSame(source, failed.toType().getCause());
        assertSame(source, failed.map(String::valueOf).getCause());
        RuntimeException raised = assertThrows(RuntimeException.class,
                () -> failed.orThrow((code, message) -> new RuntimeException(message)));
        assertSame(source, raised.getCause());
    }

    @Test
    void wrappingAnExceptionWithAnExistingCauseRetainsBothFailures() {
        RuntimeException source = new IllegalStateException("original failure");
        RuntimeException previousCause = new RuntimeException("another failure");
        Result<Void> failed = Result.failWithCause("操作失败", source);
        RuntimeException raised = assertThrows(RuntimeException.class,
                () -> failed.orThrow((code, message) -> new RuntimeException(message, previousCause)));
        assertSame(previousCause, raised.getCause());
        assertArrayEquals(new Throwable[] { source }, raised.getSuppressed());
    }

    @Test
    void causeDoesNotAppearInResultRepresentation() {
        Result<String> failed = Result.failWithCause("操作失败", new RuntimeException("original failure"));

        assertEquals(Result.fail("操作失败"), failed);
        assertFalse(failed.toString().contains("original failure"));
        assertEquals(new ObjectMapper().writeValueAsString(Result.fail("操作失败")), new ObjectMapper().writeValueAsString(failed));
        assertEquals(new ObjectMapper().writeValueAsString(IResponse.fail("操作失败")), new ObjectMapper().writeValueAsString(IResponse.fromResult(failed)));
    }
}
