package dev.w0fv1.uclient;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.w0fv1.uclient.value.UserverWebsiteCredential;
import org.apache.commons.lang3.StringUtils;

public record UserverConnection(
        int version,
        Long websiteId,
        String websiteUuid,
        String websiteSecret,
        String userTokenSecret) {
    private static final int CURRENT_VERSION = 1;
    private static final ObjectMapper JSON = new ObjectMapper();

    public UserverConnection {
        if (version != CURRENT_VERSION) {
            throw new IllegalArgumentException("Unsupported userver connection version: " + version);
        }
        if (websiteId == null || websiteId <= 0) {
            throw new IllegalArgumentException("userver connection websiteId is invalid");
        }
        websiteUuid = requireText(websiteUuid, "websiteUuid");
        websiteSecret = requireText(websiteSecret, "websiteSecret");
        userTokenSecret = requireText(userTokenSecret, "userTokenSecret");
    }

    public static UserverConnection parse(String value) {
        String json = StringUtils.trimToNull(value);
        if (json == null) {
            throw new IllegalArgumentException("userver connection is required");
        }
        try {
            return JSON.readValue(json, UserverConnection.class);
        } catch (JsonProcessingException exception) {
            if (exception.getCause() instanceof IllegalArgumentException cause) {
                throw new IllegalArgumentException(cause.getMessage(), cause);
            }
            throw new IllegalArgumentException("userver connection is invalid", exception);
        }
    }

    public static UserverConnection of(
            Long websiteId,
            String websiteUuid,
            String websiteSecret,
            String userTokenSecret) {
        return new UserverConnection(
                CURRENT_VERSION,
                websiteId,
                websiteUuid,
                websiteSecret,
                userTokenSecret);
    }

    public String toJson() {
        try {
            return JSON.writeValueAsString(this);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("userver connection cannot be serialized", exception);
        }
    }

    public UserverWebsiteCredential websiteCredential() {
        return new UserverWebsiteCredential(websiteId, websiteUuid, websiteSecret);
    }

    private static String requireText(String value, String field) {
        String text = StringUtils.trimToNull(value);
        if (text == null) {
            throw new IllegalArgumentException("userver connection " + field + " is required");
        }
        return text;
    }
}
