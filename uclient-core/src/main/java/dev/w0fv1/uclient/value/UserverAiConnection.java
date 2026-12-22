package dev.w0fv1.uclient.value;

import java.util.List;

public record UserverAiConnection(String baseUrl, String apiKey, List<String> models) {
    @Override
    public String toString() {
        return "UserverAiConnection[baseUrl=" + baseUrl + ", models=" + models + "]";
    }
}
