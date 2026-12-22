package dev.w0fv1.uclient.value;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Map;

public record AiModel(String id, AiCapability type, @JsonProperty("input_schema") Map<String, Object> inputSchema) {
}
