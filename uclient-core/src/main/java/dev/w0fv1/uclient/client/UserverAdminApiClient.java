package dev.w0fv1.uclient.client;

import org.slf4j.LoggerFactory;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import dev.w0fv1.uclient.UserverConfig;
import dev.w0fv1.uclient.dto.SaveWebsiteDto;
import dev.w0fv1.uclient.value.IResponse;
import dev.w0fv1.uclient.value.MediaTypeEnum;
import dev.w0fv1.uclient.value.UserverStatsData;
import dev.w0fv1.uclient.value.WebsiteData;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

public class UserverAdminApiClient {
    private final UserverConfig config;
    private final OkHttpClient httpClient;
    private final ObjectMapper objectMapper;

    public UserverAdminApiClient(UserverConfig config) {
        this(config, new OkHttpClient.Builder().build(), JsonMapper.shared());
    }

    public UserverAdminApiClient(UserverConfig config, OkHttpClient httpClient, ObjectMapper objectMapper) {
        this.config = config;
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
    }

    public IResponse<WebsiteData> saveWebsite(String authorization, SaveWebsiteDto saveWebsiteDto) {
        return request("POST", "/userver/website", authorization, saveWebsiteDto, WebsiteData.class);
    }

    public IResponse<WebsiteData> getWebsite(String authorization, Long id) {
        return request("GET", "/userver/website/" + id, authorization, null, WebsiteData.class);
    }

    public IResponse<WebsiteData> getWebsiteBySecret(String authorization, String secret) {
        return request("GET", "/userver/website?secret=" + URLEncoder.encode(secret, StandardCharsets.UTF_8), authorization, null, WebsiteData.class);
    }

    public IResponse<UserverStatsData> getStats(String authorization) {
        return request("GET", "/userver/stats", authorization, null, UserverStatsData.class);
    }

    private <T> IResponse<T> request(String method, String path, String authorization, Object body, Class<T> dataType) {
        try {
            String requestPath = path;
            if (!requestPath.startsWith("/")) {
                requestPath = "/" + requestPath;
            }
            HttpUrl url = HttpUrl.parse(config.getAdminUrl() + requestPath);
            if (url == null) {
                throw new IllegalArgumentException("Invalid userver admin url: " + config.getAdminUrl() + requestPath);
            }
            Request.Builder builder = new Request.Builder().url(url);
            if (authorization != null && !authorization.isBlank()) {
                builder.header("Authorization", authorization);
            }
            RequestBody requestBody = RequestBody.create(new byte[0], MediaTypeEnum.JSON.getMediaType());
            if (body != null) {
                requestBody = RequestBody.create(objectMapper.writeValueAsBytes(body), MediaTypeEnum.JSON.getMediaType());
            }
            if ("GET".equals(method)) {
                builder.get();
            } else {
                builder.method(method, requestBody);
            }
            try (Response response = httpClient.newCall(builder.build()).execute()) {
                String responseBody = "";
                if (response.body() != null) {
                    responseBody = response.body().string();
                }
                if (responseBody.isBlank()) {
                    if (response.isSuccessful()) {
                        return IResponse.success(null);
                    }
                    return IResponse.fail(String.valueOf(response.code()), response.message());
                }
                JavaType responseType = objectMapper.getTypeFactory()
                        .constructParametricType(IResponse.class, objectMapper.getTypeFactory().constructType(dataType));
                IResponse<T> parsed = objectMapper.readValue(responseBody, responseType);
                if (parsed == null) {
                    return IResponse.fail("INVALID_RESPONSE", "userver response is null");
                }
                if (!response.isSuccessful() && !parsed.isFailed()) {
                    return IResponse.fail(String.valueOf(response.code()), response.message(), parsed.getData());
                }
                return parsed;
            }
        } catch (IOException e) {
            LoggerFactory.getLogger(UserverAdminApiClient.class).warn("Userver HTTP 请求失败 method={}", method, e);
            return IResponse.fail("HTTP_ERROR", e.getMessage());
        }
    }

}
