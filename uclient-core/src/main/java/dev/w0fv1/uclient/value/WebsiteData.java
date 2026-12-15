package dev.w0fv1.uclient.value;

import dev.w0fv1.uclient.value.eunm.Status;
import lombok.Data;
import lombok.NoArgsConstructor;
import okhttp3.HttpUrl;
import org.apache.commons.lang3.StringUtils;

import java.time.OffsetDateTime;
import java.util.List;

@Data
@NoArgsConstructor
public class WebsiteData {
    private Long id;
    private String uuid;
    private String key;
    private String title;
    private String description;
    private String logoUrl;
    private String userTokenSecret;
    private String secret;
    private String domain;
    private List<String> allowedRedirectOrigins;
    private String userAgreementUrl;
    private String userPrivacyPolicyUrl;
    private String callbackPathPrefix;
    private WebsitePushMode pushMode = WebsitePushMode.HTTP_CALLBACK;
    private Status status;
    private OffsetDateTime createdTime;
    private OffsetDateTime updatedTime;

    public String paymentCallbackUrl() {
        return resolveCallbackUrl("payment");
    }

    public String userUpdateCallbackUrl() {
        return resolveCallbackUrl("user-update");
    }

    public String threadCallbackUrl() {
        return resolveCallbackUrl("thread");
    }

    public String mailCallbackUrl() {
        return resolveCallbackUrl("mail");
    }

    public String walletTransferCallbackUrl() {
        return resolveCallbackUrl("wallet-transfer");
    }

    public String resolveCallbackUrl(String eventPath) {
        String configuredDomain = StringUtils.trimToNull(domain);
        String configuredPrefix = StringUtils.trimToNull(callbackPathPrefix);
        String configuredEvent = StringUtils.trimToNull(eventPath);
        if (configuredDomain == null || configuredPrefix == null || configuredEvent == null) {
            return null;
        }
        if (!configuredPrefix.startsWith("/") || configuredPrefix.startsWith("//")
                || configuredPrefix.contains("?") || configuredPrefix.contains("#")
                || configuredEvent.contains("/") || configuredEvent.contains("?") || configuredEvent.contains("#")) {
            return null;
        }
        String callbackPath = StringUtils.stripEnd(configuredPrefix, "/") + "/" + configuredEvent;
        String baseUrl = configuredDomain;
        if (!baseUrl.startsWith("http://") && !baseUrl.startsWith("https://")) {
            boolean local = baseUrl.startsWith("localhost")
                    || baseUrl.startsWith("127.")
                    || baseUrl.startsWith("10.")
                    || baseUrl.startsWith("192.168.")
                    || baseUrl.contains(":");
            if (local) {
                baseUrl = "http://" + baseUrl;
            } else {
                baseUrl = "https://" + baseUrl;
            }
        }
        HttpUrl host = HttpUrl.parse(baseUrl);
        if (host == null) {
            return null;
        }
        HttpUrl callbackUrl = host.resolve(callbackPath);
        if (callbackUrl == null
                || !host.scheme().equals(callbackUrl.scheme())
                || !host.host().equals(callbackUrl.host())
                || host.port() != callbackUrl.port()) {
            return null;
        }
        return callbackUrl.toString();
    }
}
