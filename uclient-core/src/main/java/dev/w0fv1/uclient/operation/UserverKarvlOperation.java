package dev.w0fv1.uclient.operation;

import dev.w0fv1.uclient.value.karvl.*;
import dev.w0fv1.uclient.dto.thirdparty.PlatformRequest;
import java.util.List;
import java.util.UUID;
import java.math.BigDecimal;
import tools.jackson.databind.JsonNode;
import dev.w0fv1.uclient.value.Result;
import tools.jackson.core.type.TypeReference;

public final class UserverKarvlOperation {
    private final UserverContext context;
    private final KarvlLogin credential;

    public UserverKarvlOperation(UserverContext context, KarvlLogin credential) {
        this.context = java.util.Objects.requireNonNull(context);
        this.credential = java.util.Objects.requireNonNull(credential);
    }

    public Result<KarvlCatalog> catalog() {
        return context.userverApiClient().platformRequest(context.websiteCredential().getId(),
                context.authHeaders(), "karvl/catalog", new PlatformRequest<>(credential, null),
                new TypeReference<KarvlCatalog>() {}).toResult("Karvl catalog");
    }

    public Result<List<KarvlServer.Summary>> list() {
        return context.userverApiClient().platformRequest(context.websiteCredential().getId(),
                context.authHeaders(), "karvl/list", new PlatformRequest<>(credential, null),
                new TypeReference<List<KarvlServer.Summary>>() {}).toResult("Karvl list");
    }

    public Result<KarvlServer> detail(UUID input) {
        return context.userverApiClient().platformRequest(context.websiteCredential().getId(),
                context.authHeaders(), "karvl/detail", new PlatformRequest<>(credential, input),
                new TypeReference<KarvlServer>() {}).toResult("Karvl detail");
    }

    public Result<KarvlServer.Credential> credentials(UUID input) {
        return context.userverApiClient().platformRequest(context.websiteCredential().getId(),
                context.authHeaders(), "karvl/credentials", new PlatformRequest<>(credential, input),
                new TypeReference<KarvlServer.Credential>() {}).toResult("Karvl credentials");
    }

    public Result<JsonNode> usage(KarvlUsageQuery input) {
        return context.userverApiClient().platformRequest(context.websiteCredential().getId(),
                context.authHeaders(), "karvl/usage", new PlatformRequest<>(credential, input),
                new TypeReference<JsonNode>() {}).toResult("Karvl usage");
    }

    public Result<KarvlServer.Command> create(KarvlCreate input) {
        return context.userverApiClient().platformRequest(context.websiteCredential().getId(),
                context.authHeaders(), "karvl/create", new PlatformRequest<>(credential, input),
                new TypeReference<KarvlServer.Command>() {}).toResult("Karvl create");
    }

    public Result<KarvlServer.Command> power(KarvlPowerCommand input) {
        return context.userverApiClient().platformRequest(context.websiteCredential().getId(),
                context.authHeaders(), "karvl/power", new PlatformRequest<>(credential, input),
                new TypeReference<KarvlServer.Command>() {}).toResult("Karvl power");
    }
    public Result<KarvlServer.Command> destroy(UUID service) {
        return context.userverApiClient().platformRequest(context.websiteCredential().getId(),
                context.authHeaders(), "karvl/destroy", new PlatformRequest<>(credential, java.util.Objects.requireNonNull(service)),
                new TypeReference<KarvlServer.Command>() {}).toResult("Karvl destroy");
    }
}
