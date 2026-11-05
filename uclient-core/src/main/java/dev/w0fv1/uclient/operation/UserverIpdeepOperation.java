package dev.w0fv1.uclient.operation;

import dev.w0fv1.uclient.value.ipdeep.*;
import dev.w0fv1.uclient.dto.thirdparty.PlatformRequest;
import java.util.List;
import java.util.UUID;
import java.math.BigDecimal;
import tools.jackson.databind.JsonNode;
import dev.w0fv1.uclient.value.Result;
import tools.jackson.core.type.TypeReference;

public final class UserverIpdeepOperation {
    private final UserverContext context;
    private final IpdeepCredential credential;

    public UserverIpdeepOperation(UserverContext context, IpdeepCredential credential) {
        this.context = java.util.Objects.requireNonNull(context);
        this.credential = java.util.Objects.requireNonNull(credential);
    }

    public Result<BigDecimal> balance() {
        return context.userverApiClient().platformRequest(context.websiteCredential().getId(),
                context.authHeaders(), "ipdeep/balance", new PlatformRequest<>(credential, null),
                new TypeReference<BigDecimal>() {}).toResult("Ipdeep balance");
    }

    public Result<IpdeepStaticProxy.Page> list(IpdeepStaticProxy.Query input) {
        return context.userverApiClient().platformRequest(context.websiteCredential().getId(),
                context.authHeaders(), "ipdeep/list", new PlatformRequest<>(credential, input),
                new TypeReference<IpdeepStaticProxy.Page>() {}).toResult("Ipdeep list");
    }

    public Result<IpdeepStaticProxy> detail(Long input) {
        return context.userverApiClient().platformRequest(context.websiteCredential().getId(),
                context.authHeaders(), "ipdeep/detail", new PlatformRequest<>(credential, input),
                new TypeReference<IpdeepStaticProxy>() {}).toResult("Ipdeep detail");
    }

    public Result<List<IpdeepStaticPackage>> residentialPackages() {
        return context.userverApiClient().platformRequest(context.websiteCredential().getId(),
                context.authHeaders(), "ipdeep/residential-packages", new PlatformRequest<>(credential, null),
                new TypeReference<List<IpdeepStaticPackage>>() {}).toResult("Ipdeep residentialPackages");
    }

    public Result<List<IpdeepStaticProduct>> residentialProducts() {
        return context.userverApiClient().platformRequest(context.websiteCredential().getId(),
                context.authHeaders(), "ipdeep/residential-products", new PlatformRequest<>(credential, null),
                new TypeReference<List<IpdeepStaticProduct>>() {}).toResult("Ipdeep residentialProducts");
    }

    public Result<IpdeepPurchaseReceipt> purchase(IpdeepStaticPurchase input) {
        return context.userverApiClient().platformRequest(context.websiteCredential().getId(),
                context.authHeaders(), "ipdeep/purchase", new PlatformRequest<>(credential, input),
                new TypeReference<IpdeepPurchaseReceipt>() {}).toResult("Ipdeep purchase");
    }

    public Result<IpdeepStaticOrder> order(IpdeepOrderQuery input) {
        return context.userverApiClient().platformRequest(context.websiteCredential().getId(),
                context.authHeaders(), "ipdeep/order", new PlatformRequest<>(credential, input),
                new TypeReference<IpdeepStaticOrder>() {}).toResult("Ipdeep order");
    }

    public Result<IpdeepOrderPage> orders(IpdeepOrderPageQuery input) {
        return context.userverApiClient().platformRequest(context.websiteCredential().getId(),
                context.authHeaders(), "ipdeep/orders", new PlatformRequest<>(credential, input),
                new TypeReference<IpdeepOrderPage>() {}).toResult("Ipdeep orders");
    }

    public Result<List<IpdeepAreaNode>> areas() {
        return context.userverApiClient().platformRequest(context.websiteCredential().getId(),
                context.authHeaders(), "ipdeep/areas", new PlatformRequest<>(credential, null),
                new TypeReference<List<IpdeepAreaNode>>() {}).toResult("Ipdeep areas");
    }

    public Result<IpdeepTraffic> traffic() {
        return context.userverApiClient().platformRequest(context.websiteCredential().getId(),
                context.authHeaders(), "ipdeep/traffic", new PlatformRequest<>(credential, null),
                new TypeReference<IpdeepTraffic>() {}).toResult("Ipdeep traffic");
    }

    public Result<IpdeepPurchaseReceipt> renew(IpdeepStaticRenewal input) {
        return context.userverApiClient().platformRequest(context.websiteCredential().getId(),
                context.authHeaders(), "ipdeep/renew", new PlatformRequest<>(credential, input),
                new TypeReference<IpdeepPurchaseReceipt>() {}).toResult("Ipdeep renew");
    }

    public Result<IpdeepStaticCredential> resetPassword(Long input) {
        return context.userverApiClient().platformRequest(context.websiteCredential().getId(),
                context.authHeaders(), "ipdeep/reset-password", new PlatformRequest<>(credential, input),
                new TypeReference<IpdeepStaticCredential>() {}).toResult("Ipdeep resetPassword");
    }

    public Result<List<IpdeepDynamicRegion>> dynamicCountries() {
        return context.userverApiClient().platformRequest(context.websiteCredential().getId(),
                context.authHeaders(), "ipdeep/dynamic-countries", new PlatformRequest<>(credential, null),
                new TypeReference<List<IpdeepDynamicRegion>>() {}).toResult("Ipdeep dynamicCountries");
    }

    public Result<List<IpdeepDynamicRegion>> dynamicStates(String input) {
        return context.userverApiClient().platformRequest(context.websiteCredential().getId(),
                context.authHeaders(), "ipdeep/dynamic-states", new PlatformRequest<>(credential, input),
                new TypeReference<List<IpdeepDynamicRegion>>() {}).toResult("Ipdeep dynamicStates");
    }

    public Result<List<IpdeepDynamicRegion>> dynamicCities(IpdeepDynamicLocation input) {
        return context.userverApiClient().platformRequest(context.websiteCredential().getId(),
                context.authHeaders(), "ipdeep/dynamic-cities", new PlatformRequest<>(credential, input),
                new TypeReference<List<IpdeepDynamicRegion>>() {}).toResult("Ipdeep dynamicCities");
    }

    public Result<IpdeepWhitelistPage> whitelist(Integer input) {
        return context.userverApiClient().platformRequest(context.websiteCredential().getId(),
                context.authHeaders(), "ipdeep/whitelist", new PlatformRequest<>(credential, input),
                new TypeReference<IpdeepWhitelistPage>() {}).toResult("Ipdeep whitelist");
    }

    public Result<Void> addWhitelist(IpdeepWhitelistInput input) {
        return context.userverApiClient().platformRequest(context.websiteCredential().getId(),
                context.authHeaders(), "ipdeep/add-whitelist", new PlatformRequest<>(credential, input),
                new TypeReference<Void>() {}).toResult("Ipdeep addWhitelist");
    }

    public Result<Void> deleteWhitelist(List<Long> input) {
        return context.userverApiClient().platformRequest(context.websiteCredential().getId(),
                context.authHeaders(), "ipdeep/delete-whitelist", new PlatformRequest<>(credential, input),
                new TypeReference<Void>() {}).toResult("Ipdeep deleteWhitelist");
    }

    public Result<Void> updateDynamicPassword(String input) {
        return context.userverApiClient().platformRequest(context.websiteCredential().getId(),
                context.authHeaders(), "ipdeep/update-dynamic-password", new PlatformRequest<>(credential, input),
                new TypeReference<Void>() {}).toResult("Ipdeep updateDynamicPassword");
    }
}
