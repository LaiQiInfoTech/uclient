package cn.firco.uclient.client;

import cn.firco.uclient.value.moderation.ModerationRequest;
import cn.firco.uclient.value.moderation.ModerationResult;
import org.slf4j.LoggerFactory;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import cn.firco.uclient.UserverConfig;
import cn.firco.uclient.dto.CreateApiKeyDto;
import cn.firco.uclient.value.UserverApiKey;
import cn.firco.uclient.value.UserverAiConnection;
import cn.firco.uclient.value.UserverAiUsage;
import cn.firco.uclient.value.AiGeneration;
import cn.firco.uclient.value.AiCapability;
import cn.firco.uclient.value.AiModelList;
import cn.firco.uclient.dto.AiGenerationRequest;
import cn.firco.uclient.dto.CreateEventLog;
import cn.firco.uclient.dto.CreateHttpContentLog;
import cn.firco.uclient.dto.CreateShortLink;
import cn.firco.uclient.value.ShortLinkView;
import cn.firco.uclient.dto.CreatePayment;
import cn.firco.uclient.dto.CreateRefund;
import cn.firco.uclient.dto.CreateUThread;
import cn.firco.uclient.dto.CreateDirectUThread;
import cn.firco.uclient.dto.CreateUThreadMessage;
import cn.firco.uclient.dto.CreateUThreadSection;
import cn.firco.uclient.dto.DeleteFile;
import cn.firco.uclient.dto.GenerateFileUploadUrl;
import cn.firco.uclient.dto.PostEmailData;
import cn.firco.uclient.dto.PersonalEmailRequest;
import cn.firco.uclient.value.PersonalMailSubmission;
import cn.firco.uclient.dto.SaveMailbox;
import cn.firco.uclient.dto.UserverFileResolveRequest;
import cn.firco.uclient.dto.TrackBehavior;
import cn.firco.uclient.dto.SendNotification;
import cn.firco.uclient.dto.RegisterNotificationDevice;
import cn.firco.uclient.value.UserverNotification;
import java.util.UUID;
import cn.firco.uclient.dto.UpdateUThread;
import cn.firco.uclient.dto.UpdateUThreadSection;
import cn.firco.uclient.dto.CreateWebsiteUserTransferRequest;
import cn.firco.uclient.dto.CreateWebsiteCashout;
import cn.firco.uclient.dto.rss.UserverRssArticleDetailData;
import cn.firco.uclient.dto.rss.UserverRssArticleSummaryData;
import cn.firco.uclient.dto.rss.UserverRssSourceData;
import cn.firco.uclient.dto.user.CreateUserverUser;
import cn.firco.uclient.dto.user.WebsiteUserRoleUpdate;
import cn.firco.uclient.value.IResponse;
import cn.firco.uclient.value.LoginData;
import cn.firco.uclient.value.MediaTypeEnum;
import cn.firco.uclient.value.UThreadAiteUserData;
import cn.firco.uclient.value.UThreadData;
import cn.firco.uclient.value.UThreadInboxData;
import cn.firco.uclient.value.UThreadMessageData;
import cn.firco.uclient.value.UThreadMessageLikeState;
import cn.firco.uclient.value.UThreadMessagePage;
import cn.firco.uclient.value.UThreadMessageSlice;
import cn.firco.uclient.value.UThreadPage;
import cn.firco.uclient.value.UThreadSectionData;
import cn.firco.uclient.value.UThreadSectionPage;
import cn.firco.uclient.value.UserverAuthorization;
import cn.firco.uclient.value.UserverLoginData;
import cn.firco.uclient.value.UserverMailData;
import cn.firco.uclient.value.UserverMailMessageData;
import cn.firco.uclient.value.UserverMailMicrosoftAuthorizationData;
import cn.firco.uclient.value.UserverMailMicrosoftAuthorizationStartData;
import cn.firco.uclient.value.UserverMailboxData;
import cn.firco.uclient.value.UserverSmsMessageData;
import cn.firco.uclient.value.UserverUploadFileUrl;
import cn.firco.uclient.value.UserverFileData;
import cn.firco.uclient.value.UserverUserInfo;
import cn.firco.uclient.value.UserverWebsitePayment;
import cn.firco.uclient.value.UserverWallet;
import cn.firco.uclient.value.UserverWalletTransactionPage;
import cn.firco.uclient.value.UserverWalletTransferRequest;
import cn.firco.uclient.value.UserverCashout;
import cn.firco.uclient.value.UserverCashoutPage;
import cn.firco.base.Status;
import cn.firco.uclient.value.QrCodeOptions;
import cn.firco.uclient.value.ExchangeRateQuote;
import okhttp3.HttpUrl;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.ResponseBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import cn.firco.uclient.dto.question.AnswerInput;
import cn.firco.uclient.dto.question.QuestionInput;
import cn.firco.uclient.value.question.QuestionView;
import okhttp3.RequestBody;
import okhttp3.Response;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Currency;
import java.util.Map;

public class UserverApiClient {
    public IResponse<ExchangeRateQuote> exchangeRate(Currency base, Currency quote) {
        String path = "/exchange-rate?base=" + base.getCurrencyCode() + "&quote=" + quote.getCurrencyCode();
        return get(config.getApiUrl(), path, Map.of(), ExchangeRateQuote.class);
    }

    public HttpUrl qrCodeUrl(String content, QrCodeOptions options) {
        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException("QR code content is required");
        }
        HttpUrl.Builder url = HttpUrl.get(config.getApiUrl()).newBuilder().addPathSegment("qrcode.png")
                .addQueryParameter("content", content)
                .addQueryParameter("style", options.style().apiValue())
                .addQueryParameter("background", options.backgroundRgb() == null
                        ? options.background().apiValue() : options.backgroundRgb());
        if (options.foregroundRgb() != null) {
            url.addQueryParameter("foreground", options.foregroundRgb());
        }
        return url.build();
    }

    public byte[] generateQrCode(String content, QrCodeOptions options) {
        Request request = new Request.Builder().url(qrCodeUrl(content, options)).header("Accept", "image/png").build();
        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new IllegalStateException("QR code request failed with HTTP " + response.code());
            }
            ResponseBody body = response.body();
            MediaType type = body == null ? null : body.contentType();
            if (type == null || !"image".equals(type.type()) || !"png".equals(type.subtype())) {
                throw new IllegalStateException("Expected an image/png response");
            }
            return body.bytes();
        } catch (IOException failure) {
            throw new java.io.UncheckedIOException("Cannot download QR code", failure);
        }
    }

    public IResponse<List<String>> decodeQrCode(Long websiteId, Map<String, String> headers, byte[] image) {
        HttpUrl url = HttpUrl.get(config.getApiwUrl()).newBuilder()
                .addPathSegments("w/" + websiteId + "/file/qrcode/decode").build();
        RequestBody file = RequestBody.create(image, MediaType.get("application/octet-stream"));
        RequestBody multipart = new MultipartBody.Builder().setType(MultipartBody.FORM)
                .addFormDataPart("image", "qrcode-image", file).build();
        Request.Builder request = new Request.Builder().url(url).post(multipart);
        headers.forEach(request::header);
        try (Response response = httpClient.newCall(request.build()).execute()) {
            JavaType dataType = objectMapper.getTypeFactory().constructCollectionType(List.class, String.class);
            return UserverResponseDecoder.decode(response, objectMapper, dataType);
        } catch (IOException failure) {
            LoggerFactory.getLogger(UserverApiClient.class).warn("Userver 二维码识别请求失败", failure);
            return IResponse.failWithCause("HTTP_ERROR", "暂时无法识别二维码，请稍后重试", failure);
        }
    }

    public IResponse<QuestionView> createQuestion(Long id, Map<String, String> headers, QuestionInput input) {
        return post(config.getApiwUrl(), "/w/" + id + "/question", headers, input, QuestionView.class);
    }

    public IResponse<QuestionView> getQuestion(Long id, Map<String, String> headers, String uuid) {
        return get(config.getApiwUrl(), "/w/" + id + "/question/" + URLEncoder.encode(uuid, StandardCharsets.UTF_8),
                headers, QuestionView.class);
    }

    public IResponse<QuestionView> answerQuestion(Long id, Map<String, String> headers, String uuid, AnswerInput input) {
        return request("PUT", config.getApiwUrl(), "/w/" + id + "/question/" + URLEncoder.encode(uuid, StandardCharsets.UTF_8)
                + "/answer", headers, input, QuestionView.class);
    }

    public IResponse<cn.firco.uclient.value.article.ArticleWorkspace> listArticles(Long id, Map<String, String> headers) {
        return get(config.getApiwUrl(), "/w/" + id + "/article", headers, cn.firco.uclient.value.article.ArticleWorkspace.class);
    }

    public IResponse<cn.firco.uclient.value.article.ArticleView> saveArticle(Long id, Map<String, String> headers, String uuid, cn.firco.uclient.dto.article.ArticleInput input) {
        return request(uuid == null ? "POST" : "PUT", config.getApiwUrl(), "/w/" + id + "/article" + (uuid == null ? "" : "/" + URLEncoder.encode(uuid, StandardCharsets.UTF_8)), headers, input, cn.firco.uclient.value.article.ArticleView.class);
    }

    public IResponse<Void> deleteArticle(Long id, Map<String, String> headers, String uuid) {
        return delete(config.getApiwUrl(), "/w/" + id + "/article/" + URLEncoder.encode(uuid, StandardCharsets.UTF_8), headers, null, Void.class);
    }

    public IResponse<cn.firco.uclient.value.article.ArticleCategoryView> saveArticleCategory(Long id, Map<String, String> headers, String uuid, cn.firco.uclient.dto.article.ArticleCategoryInput input) {
        return request(uuid == null ? "POST" : "PUT", config.getApiwUrl(), "/w/" + id + "/article/category" + (uuid == null ? "" : "/" + URLEncoder.encode(uuid, StandardCharsets.UTF_8)), headers, input, cn.firco.uclient.value.article.ArticleCategoryView.class);
    }

    public IResponse<Void> deleteArticleCategory(Long id, Map<String, String> headers, String uuid) {
        return delete(config.getApiwUrl(), "/w/" + id + "/article/category/" + URLEncoder.encode(uuid, StandardCharsets.UTF_8), headers, null, Void.class);
    }
    private final UserverConfig config;
    private final OkHttpClient httpClient;
    private final ObjectMapper objectMapper;

    public UserverApiClient(UserverConfig config) {
        this(config, new OkHttpClient.Builder().build(), JsonMapper.shared());
    }

    public UserverApiClient(UserverConfig config, OkHttpClient httpClient, ObjectMapper objectMapper) {
        this.config = config;
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
    }

    public IResponse<List<ModerationResult>> checkModeration(Long id, Map<String, String> headers, ModerationRequest request) {
        return postList(config.getApiwUrl(), "/w/" + id + "/moderation/check", headers, request, ModerationResult.class);
    }

    public IResponse<UUID> pushModeration(Long id, Map<String, String> headers, ModerationRequest request) {
        return post(config.getApiwUrl(), "/w/" + id + "/moderation/push", headers, request, UUID.class);
    }

    public IResponse<UUID> sendNotification(Long id, Map<String, String> headers, SendNotification notification) {
        return post(config.getApiwUrl(), "/w/" + id + "/notification", headers, notification, UUID.class);
    }

    public IResponse<Void> bindNotificationDevice(Long id, Map<String, String> headers, String accessId, RegisterNotificationDevice device) {
        return put(config.getApiwUrl(), "/w/" + id + "/notification/device?accessId=" + URLEncoder.encode(accessId, StandardCharsets.UTF_8),
                headers, device, Void.class);
    }

    public IResponse<Boolean> disableNotificationDevice(Long id, Map<String, String> headers, String accessId, String application, String installation) {
        String query = "?accessId=" + URLEncoder.encode(accessId, StandardCharsets.UTF_8)
                + "&application=" + URLEncoder.encode(application, StandardCharsets.UTF_8)
                + "&installation=" + URLEncoder.encode(installation, StandardCharsets.UTF_8);
        return delete(config.getApiwUrl(), "/w/" + id + "/notification/device" + query, headers, null, Boolean.class);
    }

    public IResponse<List<UserverNotification>> notificationInbox(Long id, Map<String, String> headers, String accessId, String channel, int offset, int limit) {
        return getList(config.getApiwUrl(), "/w/" + id + "/notification?accessId=" + URLEncoder.encode(accessId, StandardCharsets.UTF_8)
                + "&channel=" + URLEncoder.encode(channel, StandardCharsets.UTF_8) + "&offset=" + offset + "&limit=" + limit, headers, UserverNotification.class);
    }

    public IResponse<Long> unreadNotifications(Long id, Map<String, String> headers, String accessId, String channel) {
        return get(config.getApiwUrl(), "/w/" + id + "/notification/unread?accessId=" + URLEncoder.encode(accessId, StandardCharsets.UTF_8) + "&channel=" + URLEncoder.encode(channel, StandardCharsets.UTF_8),
                headers, Long.class);
    }

    public IResponse<cn.firco.uclient.value.UThreadSubscription> getUThreadSubscription(Long id, Map<String, String> headers,
            String threadUuid, String userAccessId, String agentUuid) {
        String path = "/w/" + id + "/thread" + (threadUuid == null ? "" : "/" + URLEncoder.encode(threadUuid, StandardCharsets.UTF_8))
                + "/subscription?userAccessId=" + URLEncoder.encode(userAccessId, StandardCharsets.UTF_8);
        if (agentUuid != null) path += "&agentUuid=" + URLEncoder.encode(agentUuid, StandardCharsets.UTF_8);
        return get(config.getApiwUrl(), path, headers, cn.firco.uclient.value.UThreadSubscription.class);
    }

    public IResponse<cn.firco.uclient.value.CreatedUserAgent> createAgent(Long id, Map<String, String> headers, cn.firco.uclient.dto.CreateUserAgent request) {
        return post(config.getApiwUrl(), "/w/" + id + "/identity/agent", headers, request, cn.firco.uclient.value.CreatedUserAgent.class);
    }

    public IResponse<List<cn.firco.uclient.value.UserAgentData>> listAgents(Long id, Map<String, String> headers) {
        return getList(config.getApiwUrl(), "/w/" + id + "/identity/agent", headers, cn.firco.uclient.value.UserAgentData.class);
    }

    public IResponse<Void> revokeAgent(Long id, Map<String, String> headers, String uuid) {
        return delete(config.getApiwUrl(), "/w/" + id + "/identity/agent/" + URLEncoder.encode(uuid, StandardCharsets.UTF_8), headers, null, Void.class);
    }

    public IResponse<cn.firco.uclient.value.CreatedUserAgent> authorizeAgent(Long id, Map<String, String> headers,
            String uuid, cn.firco.uclient.dto.AuthorizeUserAgent request) {
        return put(config.getApiwUrl(), "/w/" + id + "/identity/agent/" + URLEncoder.encode(uuid, StandardCharsets.UTF_8)
                + "/authorization", headers, request, cn.firco.uclient.value.CreatedUserAgent.class);
    }

    public IResponse<cn.firco.uclient.value.UserAgentIdentity> authenticateAgent(Long id, Map<String, String> headers, String token) {
        return post(config.getApiwUrl(), "/w/" + id + "/identity/agent/authenticate", headers,
                Map.of("token", token), cn.firco.uclient.value.UserAgentIdentity.class);
    }

    public IResponse<AiModelList> getAiModels(Map<String, String> headers) {
        return aiRequest("GET", "/models", headers, null, AiModelList.class);
    }

    public IResponse<AiGeneration> generateAi(Map<String, String> headers, AiCapability capability, AiGenerationRequest generation) {
        return aiRequest("POST", "/generations", headers, Map.of("type", capability, "model", generation.model(), "input", generation.input(), "callback", generation.callback()), AiGeneration.class);
    }

    public IResponse<AiGeneration> getAiGeneration(Map<String, String> headers, AiCapability capability, String id) {
        return aiRequest("GET", "/generations/" + URLEncoder.encode(id, StandardCharsets.UTF_8) + "?type=" + capability, headers, null, AiGeneration.class);
    }

    public IResponse<AiGeneration> cancelAiGeneration(Map<String, String> headers, AiCapability capability, String id) {
        return aiRequest("POST", "/generations/" + URLEncoder.encode(id, StandardCharsets.UTF_8) + "/cancel?type=" + capability, headers, null, AiGeneration.class);
    }

    private <T> IResponse<T> aiRequest(String method, String path, Map<String, String> headers, Object body, Class<T> dataType) {
        return request(method, config.getApiUrl(), "/ai/v1" + path, headers, body,
                objectMapper.getTypeFactory().constructType(dataType), true);
    }

    public IResponse<UserverAiConnection> getAiConnection(Long id, Map<String, String> headers, AiCapability capability) {
        return get(config.getApiwUrl(), "/w/" + id + "/ai/connection?type=" + capability, headers, UserverAiConnection.class);
    }

    public IResponse<UserverAiUsage> getAiUsage(Long id, Map<String, String> headers, AiCapability capability, YearMonth month) {
        String path = "/w/" + id + "/ai/usage/summary?type=" + capability;
        if (month != null) {
            path += "&month=" + month;
        }
        return get(config.getApiwUrl(), path, headers, UserverAiUsage.class);
    }

    public IResponse<List<UserverApiKey>> listApiKeys(Long id, Map<String, String> headers) {
        return getList(config.getApiwUrl(), "/w/" + id + "/apikey", headers, UserverApiKey.class);
    }

    public IResponse<UserverApiKey> createApiKey(Long id, Map<String, String> headers, CreateApiKeyDto input) {
        return post(config.getApiwUrl(), "/w/" + id + "/apikey", headers, input, UserverApiKey.class);
    }

    public IResponse<UserverApiKey> createUserApiKey(Long id, Map<String, String> headers, Long userId, CreateApiKeyDto input) {
        return post(config.getApiwUrl(), "/w/" + id + "/apikey/user/" + userId, headers, input, UserverApiKey.class);
    }

    public IResponse<UserverApiKey> rotateApiKey(Long id, Map<String, String> headers, String uuid) {
        return post(config.getApiwUrl(), apiKeyPath(id, uuid) + "/rotate", headers, null, UserverApiKey.class);
    }

    public IResponse<Void> revokeApiKey(Long id, Map<String, String> headers, String uuid) {
        return delete(config.getApiwUrl(), apiKeyPath(id, uuid), headers, null, Void.class);
    }

    private String apiKeyPath(Long id, String uuid) {
        if (uuid == null || !uuid.matches("[A-Za-z0-9_-]{1,256}")) throw new IllegalArgumentException("无效的 API Key 标识");
        return "/w/" + id + "/apikey/" + uuid;
    }

    public IResponse<Integer> readAllNotifications(Long id, Map<String, String> headers, String accessId, String channel) {
        return put(config.getApiwUrl(), "/w/" + id + "/notification/read?accessId="
                + URLEncoder.encode(accessId, StandardCharsets.UTF_8) + "&channel=" + URLEncoder.encode(channel, StandardCharsets.UTF_8), headers, null, Integer.class);
    }

    public IResponse<Boolean> readNotification(Long id, Map<String, String> headers, String accessId, String channel, UUID notificationId) {
        return put(config.getApiwUrl(), "/w/" + id + "/notification/" + notificationId + "/read?accessId="
                + URLEncoder.encode(accessId, StandardCharsets.UTF_8) + "&channel=" + URLEncoder.encode(channel, StandardCharsets.UTF_8), headers, null, Boolean.class);
    }

    public IResponse<UserverAuthorization> login(Long id, String accessId, Map<String, String> headers) {
        return get(config.getApiwUrl(), "/w/" + id + "/identity/user/" + accessId + "/login", headers, UserverAuthorization.class);
    }

    public IResponse<UserverLoginData> login(Long id, Map<String, String> headers, LoginData login) {
        return post(config.getApiwUrl(), "/w/" + id + "/identity/login", headers, login, UserverLoginData.class);
    }

    public IResponse<UserverLoginData> createUser(Long id, Map<String, String> headers, CreateUserverUser create) {
        return post(config.getApiwUrl(), "/w/" + id + "/identity/user", headers, create, UserverLoginData.class);
    }

    public IResponse<UserverUserInfo> getUserInfo(Long id, String accessId, Map<String, String> headers) {
        return get(config.getApiwUrl(), "/w/" + id + "/identity/user/" + accessId + "/info", headers, UserverUserInfo.class);
    }

    public IResponse<List<UserverUserInfo>> listUserInfo(Long id, List<String> accessIds, Map<String, String> headers) {
        return postList(config.getApiwUrl(), "/w/" + id + "/identity/user/info/list", headers, accessIds, UserverUserInfo.class);
    }

    public IResponse<List<String>> listMutedNotificationAccounts(Long id, List<String> accessIds, Map<String, String> headers) {
        return postList(config.getApiwUrl(), "/w/" + id + "/identity/user/notification/muted", headers, accessIds, String.class);
    }

    public IResponse<UserverUserInfo> getUserByUsername(Long id, String username, Map<String, String> headers) {
        return get(config.getApiwUrl(), "/w/" + id + "/identity/user/username/" + username, headers, UserverUserInfo.class);
    }

    public IResponse<UserverUploadFileUrl> generateFileUploadUrl(Long id, Map<String, String> headers, GenerateFileUploadUrl upload) {
        return post(config.getApiwUrl(), "/w/" + id + "/file/upload-url", headers, upload, UserverUploadFileUrl.class);
    }

    public IResponse<List<UserverFileData>> resolveFiles(Long id, Map<String, String> headers, UserverFileResolveRequest request) {
        return postList(config.getApiwUrl(), "/w/" + id + "/file/resolve", headers, request, UserverFileData.class);
    }

    public IResponse<Void> deleteFile(Long id, Map<String, String> headers, DeleteFile deleteFile) {
        return delete(config.getApiwUrl(), "/w/" + id + "/file", headers, deleteFile, Void.class);
    }

    public IResponse<Void> sendMail(Long id, Map<String, String> headers, PostEmailData emailData) {
        return post(config.getApiwUrl(), "/w/" + id + "/mailbox/mail", headers, emailData, Void.class);
    }

    public IResponse<PersonalMailSubmission> sendPersonalMail(Long id, Map<String, String> headers, PersonalEmailRequest request) {
        return post(config.getApiwUrl(), "/w/" + id + "/mailbox/mail/personal", headers, request, PersonalMailSubmission.class);
    }

    public IResponse<List<UserverMailboxData>> listMailbox(Long id, Map<String, String> headers) {
        return getList(config.getApiwUrl(), "/w/" + id + "/mailbox", headers, UserverMailboxData.class);
    }

    public IResponse<UserverMailboxData> saveMailbox(Long id, Map<String, String> headers, SaveMailbox saveMailbox) {
        return post(config.getApiwUrl(), "/w/" + id + "/mailbox", headers, saveMailbox, UserverMailboxData.class);
    }

    public IResponse<Void> deleteMailbox(Long id, Long mailboxId, Map<String, String> headers) {
        return delete(config.getApiwUrl(), "/w/" + id + "/mailbox/" + mailboxId, headers, null, Void.class);
    }

    public IResponse<Integer> syncMailbox(Long id, Long mailboxId, Map<String, String> headers) {
        return post(config.getApiwUrl(), "/w/" + id + "/mailbox/" + mailboxId + "/sync", headers, null, Integer.class);
    }

    public IResponse<Void> testMailboxSmtp(Long id, Long mailboxId, Map<String, String> headers) {
        return post(config.getApiwUrl(), "/w/" + id + "/mailbox/" + mailboxId + "/test-smtp", headers, null, Void.class);
    }

    public IResponse<Void> testMailboxImap(Long id, Long mailboxId, Map<String, String> headers) {
        return post(config.getApiwUrl(), "/w/" + id + "/mailbox/" + mailboxId + "/test-imap", headers, null, Void.class);
    }

    public IResponse<List<UserverMailData>> listMailboxMail(Long id, Long mailboxId, Map<String, String> headers, Integer limit) {
        return getList(config.getApiwUrl(), "/w/" + id + "/mailbox/" + mailboxId + "/mail?limit=" + limit, headers, UserverMailData.class);
    }

    public IResponse<List<UserverMailMessageData>> listMailMessages(
            Long id,
            Long mailboxId,
            String mailboxAddress,
            Integer limit,
            OffsetDateTime since,
            Map<String, String> headers
    ) {
        StringBuilder query = new StringBuilder();
        appendQueryParam(query, "mailboxId", mailboxId);
        appendQueryParam(query, "mailboxAddress", mailboxAddress);
        appendQueryParam(query, "limit", limit);
        appendQueryParam(query, "since", since);
        return getList(config.getApiwUrl(), "/w/" + id + "/mailbox/mail" + query, headers, UserverMailMessageData.class);
    }

    public IResponse<List<UserverSmsMessageData>> listSmsMessages(
            Long id,
            Long phoneId,
            String receiverPhone,
            Integer limit,
            OffsetDateTime since,
            Map<String, String> headers
    ) {
        StringBuilder query = new StringBuilder();
        appendQueryParam(query, "phoneId", phoneId);
        appendQueryParam(query, "receiverPhone", receiverPhone);
        appendQueryParam(query, "limit", limit);
        appendQueryParam(query, "since", since);
        return getList(config.getApiwUrl(), "/w/" + id + "/phone/sms" + query, headers, UserverSmsMessageData.class);
    }

    public IResponse<UserverMailMicrosoftAuthorizationData> getMailboxMicrosoftAuthorization(Long id, Long mailboxId, Map<String, String> headers) {
        return get(config.getApiwUrl(), "/w/" + id + "/mailbox/" + mailboxId + "/oauth/outlook", headers, UserverMailMicrosoftAuthorizationData.class);
    }

    public IResponse<UserverMailMicrosoftAuthorizationStartData> startMailboxMicrosoftAuthorization(Long id, Long mailboxId, Map<String, String> headers) {
        return post(config.getApiwUrl(), "/w/" + id + "/mailbox/" + mailboxId + "/oauth/outlook/start", headers, null, UserverMailMicrosoftAuthorizationStartData.class);
    }

    public IResponse<Void> completeMailboxMicrosoftAuthorization(Long id, Long mailboxId, Map<String, String> headers) {
        return post(config.getApiwUrl(), "/w/" + id + "/mailbox/" + mailboxId + "/oauth/outlook/complete", headers, null, Void.class);
    }

    public IResponse<Void> clearMailboxMicrosoftAuthorization(Long id, Long mailboxId, Map<String, String> headers) {
        return post(config.getApiwUrl(), "/w/" + id + "/mailbox/" + mailboxId + "/oauth/outlook/clear", headers, null, Void.class);
    }

    public IResponse<UserverWebsitePayment> createPayment(Long id, Map<String, String> headers, CreatePayment createPayment) {
        return post(config.getApiwUrl(), "/w/" + id + "/payment", headers, createPayment, UserverWebsitePayment.class);
    }

    public IResponse<UserverWebsitePayment> cancelPayment(Long id, Map<String, String> headers, String uuid) {
        return post(config.getApiwUrl(), "/w/" + id + "/payment/" + uuid + "/cancel", headers, null, UserverWebsitePayment.class);
    }

    public IResponse<UserverWebsitePayment> getPaymentResult(Long id, Map<String, String> headers, String uuid) {
        return get(config.getApiwUrl(), "/w/" + id + "/payment/" + uuid + "/verify", headers, UserverWebsitePayment.class);
    }

    public IResponse<String> findPaymentUuidByOrderId(Long id, Map<String, String> headers, String orderId) {
        String path = "/w/" + id + "/payment?orderId=" + URLEncoder.encode(orderId, StandardCharsets.UTF_8);
        return get(config.getApiwUrl(), path, headers, String.class);
    }

    public IResponse<cn.firco.uclient.value.UserverRefund> refundPayment(Long id, Map<String, String> headers, String uuid, CreateRefund createRefund) {
        return post(config.getApiwUrl(), "/w/" + id + "/payment/" + uuid + "/refund", headers, createRefund, cn.firco.uclient.value.UserverRefund.class);
    }

    public IResponse<cn.firco.uclient.value.UserverRefund> getRefund(Long id, Map<String, String> headers, String requestId) {
        return get(config.getApiwUrl(), "/w/" + id + "/payment/refund/" + requestId, headers, cn.firco.uclient.value.UserverRefund.class);
    }

    public IResponse<cn.firco.uclient.value.UserverRefund> manualRefund(Long id, Map<String, String> headers, String requestId, cn.firco.uclient.dto.ManualRefundEvidence evidence) {
        return post(config.getApiwUrl(), "/w/" + id + "/payment/refund/" + requestId + "/manual", headers, evidence, cn.firco.uclient.value.UserverRefund.class);
    }

    public IResponse<UserverWallet> getWebsiteWallet(Long id, Map<String, String> headers) {
        return get(config.getApiwUrl(), "/w/" + id + "/payment/wallet", headers, UserverWallet.class);
    }

    public IResponse<UserverWalletTransactionPage> listWebsiteWalletTransactions(Long id, Map<String, String> headers, Long offset, Integer size) {
        return get(config.getApiwUrl(), "/w/" + id + "/payment/wallet/transaction?offset=" + offset + "&size=" + size, headers, UserverWalletTransactionPage.class);
    }

    public IResponse<UserverWalletTransferRequest> createWebsiteUserTransferRequest(
            Long id, Map<String, String> headers, CreateWebsiteUserTransferRequest request) {
        return post(config.getApiwUrl(), "/w/" + id + "/payment/wallet/transfer-request/user", headers,
                request, UserverWalletTransferRequest.class);
    }

    public IResponse<UserverWalletTransferRequest> transferWebsiteUserRequestIfSufficient(
            Long id, Map<String, String> headers, String requestUuid) {
        return post(config.getApiwUrl(), "/w/" + id + "/payment/wallet/transfer-request/user/"
                + requestUuid + "/transfer-if-sufficient", headers, null,
                UserverWalletTransferRequest.class);
    }

    public IResponse<UserverCashout> createWebsiteCashout(Long id, Map<String, String> headers, CreateWebsiteCashout request) {
        return post(config.getApiwUrl(), "/w/" + id + "/payment/wallet/cashout", headers, request, UserverCashout.class);
    }

    public IResponse<UserverCashoutPage> listWebsiteCashouts(Long id, Map<String, String> headers, long offset, int size) {
        return get(config.getApiwUrl(), "/w/" + id + "/payment/wallet/cashout?offset=" + offset + "&size=" + size, headers, UserverCashoutPage.class);
    }

    public IResponse<UThreadPage> listUThread(Long id, Map<String, String> headers, String sectionUuid, Integer page, Integer size) {
        String path = "/w/" + id + "/thread?page=" + page + "&size=" + size;
        if (sectionUuid != null && !sectionUuid.isBlank()) {
            path += "&sectionUuid=" + URLEncoder.encode(sectionUuid, StandardCharsets.UTF_8);
        }
        return get(config.getApiwUrl(), path, headers, UThreadPage.class);
    }

    public IResponse<UThreadPage> listUThreadByStatus(Long id, Map<String, String> headers, Status status, Integer page, Integer size) {
        return get(config.getApiwUrl(), "/w/" + id + "/thread/review?status=" + status + "&page=" + page + "&size=" + size, headers, UThreadPage.class);
    }

    public IResponse<UThreadMessagePage> listUThreadMessageByStatus(Long id, Map<String, String> headers, Status status, Integer page, Integer size) {
        return get(config.getApiwUrl(), "/w/" + id + "/thread/message/review?status=" + status + "&page=" + page + "&size=" + size, headers, UThreadMessagePage.class);
    }

    public IResponse<UThreadSectionPage> listUThreadSection(Long id, Map<String, String> headers, Integer page, Integer size) {
        return get(config.getApiwUrl(), "/w/" + id + "/thread/section?page=" + page + "&size=" + size, headers, UThreadSectionPage.class);
    }

    public IResponse<UThreadSectionData> createUThreadSection(Long id, Map<String, String> headers, CreateUThreadSection create) {
        return post(config.getApiwUrl(), "/w/" + id + "/thread/section", headers, create, UThreadSectionData.class);
    }

    public IResponse<UThreadSectionData> updateUThreadSection(Long id, Map<String, String> headers, String sectionUuid, UpdateUThreadSection update) {
        return patch(config.getApiwUrl(), "/w/" + id + "/thread/section/" + sectionUuid, headers, update, UThreadSectionData.class);
    }

    public IResponse<UThreadData> createUThread(Long id, Map<String, String> headers, CreateUThread createUThread) {
        return post(config.getApiwUrl(), "/w/" + id + "/thread", headers, createUThread, UThreadData.class);
    }

    public IResponse<UThreadData> createDirectUThread(Long id, Map<String, String> headers, CreateDirectUThread createUThread) {
        return post(config.getApiwUrl(), "/w/" + id + "/thread/direct", headers, createUThread, UThreadData.class);
    }

    public IResponse<List<UThreadInboxData>> listDirectUThreadInbox(Long id, Map<String, String> headers, String accessId) {
        return getList(config.getApiwUrl(), "/w/" + id + "/thread/direct/inbox?accessId="
                + URLEncoder.encode(accessId, StandardCharsets.UTF_8), headers, UThreadInboxData.class);
    }

    public IResponse<Void> markUThreadRead(Long id, Map<String, String> headers, String threadUuid, String accessId) {
        return put(config.getApiwUrl(), "/w/" + id + "/thread/" + threadUuid + "/read?accessId="
                + URLEncoder.encode(accessId, StandardCharsets.UTF_8), headers, null, Void.class);
    }

    public IResponse<UThreadData> closeUThread(Long id, Map<String, String> headers, String threadUuid) {
        return post(config.getApiwUrl(), "/w/" + id + "/thread/" + threadUuid + "/close", headers, null, UThreadData.class);
    }

    public IResponse<UThreadData> getUThread(Long id, Map<String, String> headers, String threadUuid) {
        return get(config.getApiwUrl(), "/w/" + id + "/thread/" + threadUuid, headers, UThreadData.class);
    }

    public IResponse<UThreadData> updateUThread(Long id, Map<String, String> headers, String threadUuid, UpdateUThread updateUThread) {
        return patch(config.getApiwUrl(), "/w/" + id + "/thread/" + threadUuid, headers, updateUThread, UThreadData.class);
    }

    public IResponse<UThreadMessagePage> listUThreadMessage(Long id, Map<String, String> headers, String threadUuid, String viewerAccessId, Integer page, Integer size) {
        String path = "/w/" + id + "/thread/" + threadUuid + "/message?page=" + page + "&size=" + size;
        if (viewerAccessId != null && !viewerAccessId.isBlank()) {
            path += "&viewerAccessId=" + URLEncoder.encode(viewerAccessId, StandardCharsets.UTF_8);
        }
        return get(config.getApiwUrl(), path, headers, UThreadMessagePage.class);
    }

    public IResponse<List<UThreadAiteUserData>> listUThreadAiteUser(Long id, Map<String, String> headers, String threadUuid) {
        return getList(config.getApiwUrl(), "/w/" + id + "/thread/" + threadUuid + "/aite-user", headers, UThreadAiteUserData.class);
    }

    public IResponse<UThreadMessageData> createUThreadMessage(Long id, Map<String, String> headers, String threadUuid, CreateUThreadMessage createUThreadMessage) {
        return post(config.getApiwUrl(), "/w/" + id + "/thread/" + threadUuid + "/message", headers, createUThreadMessage, UThreadMessageData.class);
    }

    public IResponse<UThreadMessageLikeState> setUThreadMessageLike(
            Long id,
            Map<String, String> headers,
            String threadUuid,
            String messageUuid,
            String accessId,
            boolean liked
    ) {
        String path = "/w/" + id + "/thread/" + threadUuid + "/message/" + messageUuid
                + "/like?accessId=" + URLEncoder.encode(accessId, StandardCharsets.UTF_8);
        if (liked) {
            return put(config.getApiwUrl(), path, headers, null, UThreadMessageLikeState.class);
        }
        return delete(config.getApiwUrl(), path, headers, null, UThreadMessageLikeState.class);
    }

    public IResponse<UThreadMessageData> updateUThreadMessageStatus(Long id, Map<String, String> headers, String messageUuid, Status status) {
        return patch(config.getApiwUrl(), "/w/" + id + "/thread/message/" + messageUuid + "/status?status=" + status, headers, null, UThreadMessageData.class);
    }

    public IResponse<Void> createEventLog(Long id, Map<String, String> headers, CreateEventLog createEventLog) {
        return post(config.getApiwUrl(), "/w/" + id + "/event-log", headers, createEventLog, Void.class);
    }

    public IResponse<Void> createHttpContentLog(Long id, Map<String, String> headers, CreateHttpContentLog log) {
        return post(config.getApiwUrl(), "/w/" + id + "/event-log/http-content-log", headers, log, Void.class);
    }

    public IResponse<Void> track(Long id, Map<String, String> headers, TrackBehavior behavior) {
        return post(config.getApiwUrl(), "/w/" + id + "/counter/track", headers, behavior, Void.class);
    }

    public IResponse<ShortLinkView> createShortLink(Map<String, String> headers, CreateShortLink input) {
        return post(config.getApiUrl(), "/short-link", headers, input, ShortLinkView.class);
    }

    public IResponse<List<UserverRssSourceData>> listRssSources(Long id, Map<String, String> headers, Integer limit) {
        String path = "/w/" + id + "/rss/source" + (limit != null ? "?limit=" + limit : "");
        return getList(config.getApiwUrl(), path, headers, UserverRssSourceData.class);
    }

    public IResponse<List<UserverRssArticleSummaryData>> listRssArticles(Long id, Map<String, String> headers, Long sourceId, String keyword, OffsetDateTime since, Integer limit) {
        StringBuilder query = new StringBuilder("?");
        if (sourceId != null) {
            query.append("sourceId=").append(sourceId).append("&");
        }
        if (keyword != null && !keyword.isBlank()) {
            query.append("keyword=").append(URLEncoder.encode(keyword, StandardCharsets.UTF_8)).append("&");
        }
        if (since != null) {
            query.append("since=").append(URLEncoder.encode(since.toString(), StandardCharsets.UTF_8)).append("&");
        }
        if (limit != null) {
            query.append("limit=").append(limit).append("&");
        }
        String queryString = query.length() > 1 ? query.substring(0, query.length() - 1) : "";
        return getList(config.getApiwUrl(), "/w/" + id + "/rss/article" + queryString, headers, UserverRssArticleSummaryData.class);
    }

    public IResponse<UserverRssArticleDetailData> getRssArticleDetail(Long id, Map<String, String> headers, Long articleId, String articleUuid, String format) {
        StringBuilder query = new StringBuilder("?");
        if (articleId != null) {
            query.append("articleId=").append(articleId).append("&");
        }
        if (articleUuid != null && !articleUuid.isBlank()) {
            query.append("articleUuid=").append(URLEncoder.encode(articleUuid, StandardCharsets.UTF_8)).append("&");
        }
        if (format != null && !format.isBlank()) {
            query.append("format=").append(URLEncoder.encode(format, StandardCharsets.UTF_8)).append("&");
        }
        String queryString = query.length() > 1 ? query.substring(0, query.length() - 1) : "";
        return get(config.getApiwUrl(), "/w/" + id + "/rss/article/detail" + queryString, headers, UserverRssArticleDetailData.class);
    }

    private <T> IResponse<T> get(String baseUrl, String path, Map<String, String> headers, Class<T> dataType) {
        return request("GET", baseUrl, path, headers, null, dataType);
    }

    private <T> IResponse<T> post(String baseUrl, String path, Map<String, String> headers, Object body, Class<T> dataType) {
        return request("POST", baseUrl, path, headers, body, dataType);
    }

    private <T> IResponse<T> put(String baseUrl, String path, Map<String, String> headers, Object body, Class<T> dataType) {
        return request("PUT", baseUrl, path, headers, body, dataType);
    }

    public IResponse<Void> updateUserRoles(
            Long id,
            String accessId,
            Map<String, String> headers,
            WebsiteUserRoleUpdate update
    ) {
        return post(config.getApiwUrl(), "/w/" + id + "/identity/user/" + accessId + "/role", headers, update, Void.class);
    }

    private static void appendQueryParam(StringBuilder query, String name, Object value) {
        if (value == null || value instanceof String text && text.isBlank()) {
            return;
        }
        query.append(query.isEmpty() ? '?' : '&')
                .append(name)
                .append('=')
                .append(URLEncoder.encode(value.toString(), StandardCharsets.UTF_8));
    }

    private <T> IResponse<List<T>> postList(String baseUrl, String path, Map<String, String> headers, Object body, Class<T> itemType) {
        JavaType dataType = objectMapper.getTypeFactory().constructCollectionType(List.class, itemType);
        return request("POST", baseUrl, path, headers, body, dataType);
    }

    private <T> IResponse<T> patch(String baseUrl, String path, Map<String, String> headers, Object body, Class<T> dataType) {
        return request("PATCH", baseUrl, path, headers, body, dataType);
    }

    private <T> IResponse<T> delete(String baseUrl, String path, Map<String, String> headers, Object body, Class<T> dataType) {
        return request("DELETE", baseUrl, path, headers, body, dataType);
    }

    private <T> IResponse<List<T>> getList(String baseUrl, String path, Map<String, String> headers, Class<T> itemType) {
        JavaType dataType = objectMapper.getTypeFactory().constructCollectionType(List.class, itemType);
        return request("GET", baseUrl, path, headers, null, dataType);
    }

    private <T> IResponse<T> request(String method, String baseUrl, String path, Map<String, String> headers, Object body, Class<T> dataType) {
        JavaType javaType = objectMapper.getTypeFactory().constructType(dataType);
        return request(method, baseUrl, path, headers, body, javaType);
    }

    private <T> IResponse<T> request(String method, String baseUrl, String path, Map<String, String> headers, Object body, JavaType dataType) {
        return request(method, baseUrl, path, headers, body, dataType, false);
    }

    private <T> IResponse<T> request(String method, String baseUrl, String path, Map<String, String> headers, Object body, JavaType dataType, boolean rawAiResponse) {
        try {
            String requestPath = path;
            if (!requestPath.startsWith("/")) {
                requestPath = "/" + requestPath;
            }
            HttpUrl url = HttpUrl.parse(baseUrl + requestPath);
            if (url == null) {
                throw new IllegalArgumentException("Invalid userver url: " + baseUrl + requestPath);
            }
            Request.Builder builder = new Request.Builder().url(url);
            if (headers != null) {
                headers.forEach(builder::header);
            }
            RequestBody requestBody = RequestBody.create(new byte[0], MediaTypeEnum.JSON.getMediaType());
            if (body != null) {
                requestBody = RequestBody.create(objectMapper.writeValueAsBytes(body), MediaTypeEnum.JSON.getMediaType());
            }
            if ("GET".equals(method)) {
                builder.get();
            } else if ("DELETE".equals(method)) {
                if (body == null) {
                    builder.delete();
                } else {
                    builder.delete(requestBody);
                }
            } else {
                builder.method(method, requestBody);
            }
            try (Response response = httpClient.newCall(builder.build()).execute()) {
                return rawAiResponse ? UserverResponseDecoder.decodeAi(response, objectMapper, dataType) : UserverResponseDecoder.decode(response, objectMapper, dataType);
            }
        } catch (IOException e) {
            LoggerFactory.getLogger(UserverApiClient.class).warn("Userver HTTP 请求失败 method={}", method, e);
            return IResponse.failWithCause("HTTP_ERROR", e.getMessage(), e);
        }
    }

    public IResponse<UThreadMessageSlice> listDirectUThreadMessages(Long id, Map<String, String> headers,
            String threadUuid, String accessId, String before, int limit) {
        String path = "/w/" + id + "/thread/" + URLEncoder.encode(threadUuid, StandardCharsets.UTF_8)
                + "/history?accessId=" + URLEncoder.encode(accessId, StandardCharsets.UTF_8) + "&limit=" + limit;
        if (before != null) path += "&before=" + URLEncoder.encode(before, StandardCharsets.UTF_8);
        return get(config.getApiwUrl(), path, headers, UThreadMessageSlice.class);
    }

    public IResponse<Void> markUThreadReadThrough(Long id, Map<String, String> headers, String threadUuid, String accessId, String messageUuid) {
        String path = "/w/" + id + "/thread/" + URLEncoder.encode(threadUuid, StandardCharsets.UTF_8)
                + "/read-through?accessId=" + URLEncoder.encode(accessId, StandardCharsets.UTF_8)
                + "&messageUuid=" + URLEncoder.encode(messageUuid, StandardCharsets.UTF_8);
        return put(config.getApiwUrl(), path, headers, null, Void.class);
    }
}
