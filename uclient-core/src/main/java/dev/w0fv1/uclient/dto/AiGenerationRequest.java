package dev.w0fv1.uclient.dto;

import java.util.Map;

public record AiGenerationRequest(String model, Map<String, Object> input, boolean callback) {
    public AiGenerationRequest(String model, Map<String, Object> input) {
        this(model, input, false);
    }
}
