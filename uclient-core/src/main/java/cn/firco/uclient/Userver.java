package cn.firco.uclient;

import cn.firco.base.Result;
import cn.firco.uclient.authorizer.AccessAuth;
import cn.firco.uclient.authorizer.AccessAuthorizer;
import cn.firco.uclient.authorizer.AccessControlException;
import cn.firco.uclient.authorizer.AccessTokenCodec;
import cn.firco.uclient.client.UserverApiClient;
import cn.firco.uclient.dto.CreateEventLog;
import cn.firco.uclient.dto.CreateHttpContentLog;
import cn.firco.uclient.dto.CreatePayment;
import cn.firco.uclient.dto.CreateRefund;
import cn.firco.uclient.dto.CreateUThread;
import cn.firco.uclient.dto.CreateWebsiteUserTransferRequest;
import cn.firco.uclient.dto.ManualRefundEvidence;
import cn.firco.uclient.dto.PostEmailData;
import cn.firco.uclient.value.PersonalMailSubmission;
import cn.firco.uclient.dto.RegisterNotificationDevice;
import cn.firco.uclient.dto.SaveMailbox;
import cn.firco.uclient.dto.SendNotification;
import cn.firco.uclient.dto.article.ArticleInput;
import cn.firco.uclient.dto.rss.UserverRssArticleDetailData;
import cn.firco.uclient.dto.rss.UserverRssArticleSummaryData;
import cn.firco.uclient.dto.rss.UserverRssSourceData;
import cn.firco.uclient.dto.user.CreateUserverUser;
import cn.firco.uclient.operation.UserverAgentOperation;
import cn.firco.uclient.operation.UserverApiKeyOperation;
import cn.firco.uclient.operation.UserverAiOperation;
import cn.firco.uclient.operation.UserverArticleOperation;
import cn.firco.uclient.operation.UserverCallbackOperation;
import cn.firco.uclient.operation.UserverContext;
import cn.firco.uclient.operation.UserverEventLogOperation;
import cn.firco.uclient.operation.UserverFileOperation;
import cn.firco.uclient.operation.UserverHttpContentLogOperation;
import cn.firco.uclient.operation.UserverMailOperation;
import cn.firco.uclient.operation.UserverNotificationOperation;
import cn.firco.uclient.operation.UserverModerationOperation;
import cn.firco.uclient.operation.UserverPaymentOperation;
import cn.firco.uclient.operation.UserverQuestionOperation;
import cn.firco.uclient.operation.UserverRssOperation;
import cn.firco.uclient.operation.UserverShortLinkOperation;
import cn.firco.uclient.operation.UserverThreadOperation;
import cn.firco.uclient.operation.UserverTrackingOperation;
import cn.firco.uclient.operation.UserverUserOperation;
import cn.firco.uclient.operation.UserverWalletOperation;
import cn.firco.uclient.value.LoginData;
import cn.firco.uclient.value.QrCodeOptions;
import cn.firco.uclient.value.ExchangeRateQuote;
import cn.firco.uclient.value.UserverWebsiteCredential;
import cn.firco.uclient.value.ShortLinkView;
import cn.firco.uclient.value.UserverAuthorization;
import cn.firco.uclient.value.UserverFileData;
import cn.firco.uclient.value.UserverFileUpload;
import cn.firco.uclient.value.UserverLoginData;
import cn.firco.uclient.value.UserverMailMessageData;
import cn.firco.uclient.value.UserverMailMicrosoftAuthorizationData;
import cn.firco.uclient.value.UserverMailMicrosoftAuthorizationStartData;
import cn.firco.uclient.value.UserverMailboxData;
import cn.firco.uclient.value.UserverNotification;
import cn.firco.uclient.value.UserverRefund;
import cn.firco.uclient.value.UserverSmsMessageData;
import cn.firco.uclient.value.UserverTokenAudience;
import cn.firco.uclient.value.UserverUploadFileUrl;
import cn.firco.uclient.value.UserverUserInfo;
import cn.firco.uclient.value.UserverWalletTransferRequest;
import cn.firco.uclient.value.UserverWebsitePayment;
import cn.firco.uclient.value.eunm.AuthType;
import cn.firco.uclient.value.eunm.Role;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Currency;
import java.util.Set;
import java.util.UUID;

public class Userver {
    private static final AccessTokenCodec TOKENS = new AccessTokenCodec();
    private static final AccessAuthorizer AUTHORIZER = new AccessAuthorizer();
    private final UserverContext context;

    public String qrCodeUrl(String content) {
        return qrCodeUrl(content, QrCodeOptions.DEFAULT);
    }

    public String qrCodeUrl(String content, QrCodeOptions options) {
        return context.userverApiClient().qrCodeUrl(content, options).toString();
    }

    public byte[] generateQrCode(String content) {
        return generateQrCode(content, QrCodeOptions.DEFAULT);
    }

    public byte[] generateQrCode(String content, QrCodeOptions options) {
        return context.userverApiClient().generateQrCode(content, options);
    }

    public Result<ExchangeRateQuote> exchangeRate(Currency base, Currency quote) {
        return context.userverApiClient().exchangeRate(base, quote).requireData("查询汇率");
    }

    public Result<List<String>> decodeQrCode(byte[] image) {
        UserverWebsiteCredential credential = context.websiteCredential();
        return context.userverApiClient().decodeQrCode(credential.getId(), context.authHeaders(), image)
                .requireData("识别二维码");
    }

    public UserverWeb web() {
        throw new IllegalStateException("Website web integration is required");
    }

    public AccessAuth authenticate(String authorization, Role role) {
        return authenticate(config(), authorization, null, role);
    }

    public static AccessAuth authenticate(UserverConfig site, String token, String deviceId, Role role) {
        AccessAuth auth = AccessAuth.AnonymousAccessAuth();
        if (token != null && !token.isBlank()) {
            auth = TOKENS.decodeAuthorizationHeader(
                    token,
                    UserverTokenAudience.website(site.getWebsiteCredential().getUuid()),
                    site.getUserTokenSecret());
        }
        auth.setDeviceId(deviceId);

        AccessAuthorizer.AuthResult result = AUTHORIZER.authorize(
                auth,
                role);
        if (result != AccessAuthorizer.AuthResult.PASS) {
            throw new AccessControlException(result);
        }
        return auth;
    }

    public UserverConfig config() {
        return context.userverConfig();
    }

    private final UserverAgentOperation agentOperation;

    public UserverAgentOperation agents() {
        return agentOperation;
    }

    private final UserverNotificationOperation notificationOperation;
    private final UserverModerationOperation moderationOperation;
    private final UserverCallbackOperation callbackOperation;
    private final UserverFileOperation fileOperation;
    private final UserverUserOperation userOperation;
    private final UserverMailOperation mailOperation;
    private final UserverPaymentOperation paymentOperation;
    private final UserverThreadOperation threadOperation;
    private final UserverEventLogOperation eventLogOperation;
    private final UserverHttpContentLogOperation httpContentLogOperation;
    private final UserverTrackingOperation trackingOperation;
    private final UserverRssOperation rssOperation;
    private final UserverQuestionOperation questionOperation;
    private final UserverArticleOperation articleOperation;
    private final UserverWalletOperation walletOperation;
    private final UserverApiKeyOperation apiKeyOperation;
    private final UserverAiOperation aiOperation;
    private final UserverShortLinkOperation shortLinkOperation;

    public Userver(UserverConfig userverConfig) {
        this(userverConfig, new UserverApiClient(userverConfig));
    }

    public Userver(UserverConfig userverConfig, UserverApiClient userverApiClient) {
        this.context = new UserverContext(userverConfig, userverApiClient);
        this.agentOperation = new UserverAgentOperation(context);
        this.notificationOperation = new UserverNotificationOperation(context);
        this.moderationOperation = new UserverModerationOperation(context);
        this.callbackOperation = new UserverCallbackOperation(context);
        this.fileOperation = new UserverFileOperation(context);
        this.userOperation = new UserverUserOperation(context);
        this.mailOperation = new UserverMailOperation(context);
        this.paymentOperation = new UserverPaymentOperation(context);
        this.threadOperation = new UserverThreadOperation(context);
        this.eventLogOperation = new UserverEventLogOperation(context);
        this.httpContentLogOperation = new UserverHttpContentLogOperation(context);
        this.trackingOperation = new UserverTrackingOperation(context);
        this.rssOperation = new UserverRssOperation(context);
        this.questionOperation = new UserverQuestionOperation(context);
        this.articleOperation = new UserverArticleOperation(context);
        this.walletOperation = new UserverWalletOperation(context);
        this.apiKeyOperation = new UserverApiKeyOperation(context);
        this.aiOperation = new UserverAiOperation(context);
        this.shortLinkOperation = new UserverShortLinkOperation(context);
    }

    public UserverThreadOperation threads() {
        return threadOperation;
    }

    public UserverModerationOperation moderation() {
        return moderationOperation;
    }

    public UserverNotificationOperation notifications() {
        return notificationOperation;
    }

    public UserverCallbackOperation callbacks() {
        return callbackOperation;
    }

    public UserverFileOperation files() {
        return fileOperation;
    }

    public UserverUserOperation users() {
        return userOperation;
    }

    public UserverMailOperation mail() {
        return mailOperation;
    }

    public UserverPaymentOperation payments() {
        return paymentOperation;
    }

    public UserverEventLogOperation eventLogs() {
        return eventLogOperation;
    }

    public UserverHttpContentLogOperation httpContentLogs() {
        return httpContentLogOperation;
    }

    public UserverTrackingOperation tracking() {
        return trackingOperation;
    }

    public UserverRssOperation rss() {
        return rssOperation;
    }

    public UserverWalletOperation wallet() {
        return walletOperation;
    }

    public UserverAiOperation ai() {
        return aiOperation;
    }

    public UserverApiKeyOperation keys() {
        return apiKeyOperation;
    }

    public UserverShortLinkOperation shortLinks() {
        return shortLinkOperation;
    }

    public Result<ShortLinkView> createShortLink(String targetUrl) {
        return shortLinkOperation.create(targetUrl);
    }

    public Result<UUID> sendNotification(SendNotification notification) {
        return notificationOperation.send(notification);
    }

    public Result<Void> bindNotificationDevice(String accessId, RegisterNotificationDevice device) {
        return notificationOperation.bind(accessId, device);
    }

    public Result<Boolean> disableNotificationDevice(String accessId, String application, String installation) {
        return notificationOperation.disable(accessId, application, installation);
    }

    public Result<List<UserverNotification>> notificationInbox(String accessId, String channel, int offset, int limit) {
        return notificationOperation.inbox(accessId, channel, offset, limit);
    }

    public Result<Long> unreadNotifications(String accessId, String channel) {
        return notificationOperation.unread(accessId, channel);
    }

    public Result<Integer> readAllNotifications(String accessId, String channel) {
        return notificationOperation.readAll(accessId, channel);
    }

    public Result<Boolean> readNotification(String accessId, String channel, UUID id) {
        return notificationOperation.read(accessId, channel, id);
    }

    public Result<List<UserverRssSourceData>> listRssSources(Integer limit) {
        return rssOperation.listRssSources(limit);
    }

    public UserverQuestionOperation question() { return questionOperation; }

    public UserverArticleOperation article() { return articleOperation; }

    public Result<List<UserverRssArticleSummaryData>> listRssArticles(Long sourceId, String keyword, OffsetDateTime since, Integer limit) {
        return rssOperation.listRssArticles(sourceId, keyword, since, limit);
    }

    public Result<UserverRssArticleDetailData> getRssArticleDetail(Long articleId, String articleUuid, String format) {
        return rssOperation.getRssArticleDetail(articleId, articleUuid, format);
    }

    public Result<Void> authenticateCallback(String uuid, String secret) {
        return callbackOperation.authenticateCallback(uuid, secret);
    }

    public Result<UserverUploadFileUrl> generateFileUploadUrl(AccessAuth auth, UserverFileUpload upload) {
        return fileOperation.generateFileUploadUrl(auth, upload);
    }

    public Result<UserverUploadFileUrl> generateFileUploadUrl(String accessId, UserverFileUpload upload) {
        return fileOperation.generateFileUploadUrl(accessId, upload);
    }

    public Result<UserverUploadFileUrl> generateWebsiteFileUploadUrl(UserverFileUpload upload) {
        return fileOperation.generateWebsiteFileUploadUrl(upload);
    }

    public Result<List<UserverFileData>> resolveFiles(String accessId, List<Long> fileIds) {
        return fileOperation.resolveFiles(accessId, fileIds);
    }

    public Result<Void> deleteWebsiteFile(Long fileId, String downloadUrl) {
        return fileOperation.deleteWebsiteFile(fileId, downloadUrl);
    }

    public Result<UserverUserInfo> getUserInfo(AccessAuth auth) {
        return userOperation.getUserInfo(auth);
    }

    public Result<List<UserverUserInfo>> listUserInfo(List<String> accessIds) {
        return userOperation.listUserInfo(accessIds);
    }

    public Result<UserverAuthorization> authorize(AccessAuth auth) {
        return userOperation.authorize(auth);
    }

    public static final String NOTIFICATION_SUPPRESSED_CODE = "SUPPRESSED";

    public Result<List<String>> listMutedNotificationAccounts(List<String> accessIds) {
        return userOperation.listMutedNotificationAccounts(accessIds);
    }

    public Result<PersonalMailSubmission> sendPersonalMail(String accessId, PostEmailData emailData) {
        return mailOperation.sendPersonalMail(accessId, emailData);
    }

    public Result<Void> sendMail(PostEmailData emailData) {
        return mailOperation.sendMail(emailData);
    }

    public Result<List<UserverMailboxData>> listMailbox() {
        return mailOperation.listMailbox();
    }

    public Result<UserverMailboxData> saveMailbox(SaveMailbox saveMailbox) {
        return mailOperation.saveMailbox(saveMailbox);
    }

    public Result<UserverLoginData> login(LoginData login) {
        return userOperation.login(login);
    }

    public Result<UserverLoginData> loginByPassword(String account, String password) {
        return login(new LoginData(account, password, AuthType.PASSWORD));
    }

    public Result<UserverLoginData> loginByBasicAuthorization(String authorization) {
        Result<LoginData> login = LoginData.fromBasicAuthorization(authorization);
        if (login.isFailed()) {
            return Result.fail(login);
        }
        return login(login.getData());
    }

    public Result<UserverLoginData> loginByToken(String token) {
        return login(new LoginData(token, AuthType.TOKEN));
    }

    public Result<UserverLoginData> loginByCode(String account, String code) {
        LoginData login = new LoginData();
        login.setAuthType(AuthType.CODE);
        login.setAccount(account);
        login.setCode(code);
        return login(login);
    }

    public Result<UserverLoginData> loginById(Long userId) {
        LoginData login = new LoginData();
        login.setAuthType(AuthType.ID);
        login.setUserId(userId);
        return login(login);
    }

    public Result<UserverLoginData> loginByWechat(String code, String state) {
        LoginData login = new LoginData();
        login.setAuthType(AuthType.WECHAT);
        login.setCode(code);
        login.setState(state);
        return login(login);
    }

    public Result<UserverLoginData> loginByQq(String code, String state) {
        LoginData login = new LoginData();
        login.setAuthType(AuthType.QQ);
        login.setCode(code);
        login.setState(state);
        return login(login);
    }

    public Result<UserverLoginData> loginByWebsiteAccessToken(String accessToken) {
        return login(new LoginData(accessToken, AuthType.WEBSITE_ACCESS_TOKEN));
    }

    public Result<UserverLoginData> createUser(CreateUserverUser create) {
        return userOperation.createUser(create);
    }

    public Result<UserverUserInfo> getUserByUsername(String username) {
        return userOperation.getUserByUsername(username);
    }

    public Result<Void> updateUserRoles(
            String accessId,
            Set<Role> roles
    ) {
        return userOperation.updateUserRoles(accessId, roles);
    }

    public Result<Void> deleteMailbox(Long mailboxId) {
        return mailOperation.deleteMailbox(mailboxId);
    }

    public Result<Void> testMailboxSmtp(Long mailboxId) {
        return mailOperation.testMailboxSmtp(mailboxId);
    }

    public Result<Void> testMailboxImap(Long mailboxId) {
        return mailOperation.testMailboxImap(mailboxId);
    }

    public Result<List<UserverMailMessageData>> listMailMessages(
            Long mailboxId,
            String mailboxAddress,
            Integer limit,
            OffsetDateTime since
    ) {
        return context.userverApiClient().listMailMessages(
                        context.websiteCredential().getId(), mailboxId, mailboxAddress, limit, since, context.authHeaders())
                .dataOrElse("获取最近邮件", List.of());
    }

    public Result<List<UserverSmsMessageData>> listSmsMessages(
            Long phoneId,
            String receiverPhone,
            Integer limit,
            OffsetDateTime since
    ) {
        return context.userverApiClient().listSmsMessages(
                        context.websiteCredential().getId(), phoneId, receiverPhone, limit, since, context.authHeaders())
                .dataOrElse("获取最近短信", List.of());
    }

    public Result<UserverMailMicrosoftAuthorizationData> getMailboxMicrosoftAuthorization(Long mailboxId) {
        return mailOperation.getMailboxMicrosoftAuthorization(mailboxId);
    }

    public Result<UserverMailMicrosoftAuthorizationStartData> startMailboxMicrosoftAuthorization(Long mailboxId) {
        return mailOperation.startMailboxMicrosoftAuthorization(mailboxId);
    }

    public Result<Void> completeMailboxMicrosoftAuthorization(Long mailboxId) {
        return mailOperation.completeMailboxMicrosoftAuthorization(mailboxId);
    }

    public Result<Void> clearMailboxMicrosoftAuthorization(Long mailboxId) {
        return mailOperation.clearMailboxMicrosoftAuthorization(mailboxId);
    }

    public Result<UserverWebsitePayment> createPayment(CreatePayment createPayment) {
        return paymentOperation.createPayment(createPayment);
    }

    public Result<UserverWebsitePayment> cancelPayment(String paymentUuid) {
        return paymentOperation.cancelPayment(paymentUuid);
    }

    public Result<UserverWebsitePayment> getPaymentResult(String paymentUuid) {
        return paymentOperation.getPaymentResult(paymentUuid);
    }

    public Result<String> findPaymentUuidByOrderId(String orderId) {
        return paymentOperation.findPaymentUuidByOrderId(orderId);
    }

    public Result<UserverRefund> refundPayment(CreateRefund createRefund) {
        return paymentOperation.refundPayment(createRefund);
    }

    public Result<UserverRefund> getRefund(String requestId) {
        return paymentOperation.getRefund(requestId);
    }

    public Result<UserverRefund> manualRefund(String requestId, ManualRefundEvidence evidence) {
        return paymentOperation.manualRefund(requestId, evidence);
    }

    public Result<UserverWalletTransferRequest> createWebsiteUserTransferRequest(
            CreateWebsiteUserTransferRequest request) {
        return walletOperation.createUserTransferRequest(request);
    }

    public Result<UserverWalletTransferRequest> transferWebsiteUserRequestIfSufficient(String requestUuid) {
        return walletOperation.transferUserRequestIfSufficient(requestUuid);
    }

    public Uinbox inbox(String accessId, String channel) {
        return new Uinbox(notificationOperation, accessId, channel);
    }

    public List<Ufile> resolveUfiles(String accessId, List<Long> ids) {
        return fileOperation.resolveFiles(accessId, ids).orThrow(UserverException::new).stream()
                .map(file -> new Ufile(fileOperation, file)).toList();
    }

    public Uquestion uquestion(String uuid) {
        return new Uquestion(questionOperation, uuid);
    }

    public Uquestion createUquestion(String question) {
        return uquestion(questionOperation.create(question).orThrow(UserverException::new).uuid());
    }

    public Uarticle uarticle(String uuid) {
        return new Uarticle(articleOperation, uuid);
    }

    public Uarticle createUarticle(ArticleInput input) {
        return uarticle(articleOperation.save(null, input).orThrow(UserverException::new).uuid());
    }

    public Upayment upayment(String uuid) {
        return new Upayment(paymentOperation, uuid);
    }

    public Upayment createUpayment(CreatePayment input) {
        return upayment(paymentOperation.createPayment(input).orThrow(UserverException::new).getUuid());
    }

    public Urefund urefund(String requestId) {
        return new Urefund(paymentOperation, requestId);
    }

    public Urefund createUrefund(CreateRefund input) {
        return urefund(paymentOperation.refundPayment(input).orThrow(UserverException::new).requestId());
    }

    public Umailbox umailbox(long id) {
        return new Umailbox(mailOperation, id);
    }

    public Uthread createUthread(CreateUThread input) {
        return uthread(threadOperation.createUThread(input).orThrow(UserverException::new).getUuid());
    }

    public Uthread uthread(String uuid) {
        return new Uthread(threadOperation, uuid);
    }

    public Result<Void> createEventLog(CreateEventLog createEventLog) {
        return eventLogOperation.createEventLog(createEventLog);
    }

    public Result<Void> createHttpContentLog(CreateHttpContentLog log) {
        return httpContentLogOperation.create(log);
    }

    public Result<Void> track(String key) {
        return trackingOperation.track(key);
    }

    public String buildPayUrl(String paymentUuid) {
        return paymentOperation.buildPayUrl(paymentUuid);
    }

}
