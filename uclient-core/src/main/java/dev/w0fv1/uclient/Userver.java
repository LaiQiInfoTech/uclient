package dev.w0fv1.uclient;

import dev.w0fv1.uclient.authorizer.AccessAuth;
import dev.w0fv1.uclient.authorizer.AccessAuthorizer;
import dev.w0fv1.uclient.authorizer.AccessControlException;
import dev.w0fv1.uclient.authorizer.AccessTokenCodec;
import dev.w0fv1.uclient.client.UserverApiClient;
import dev.w0fv1.uclient.dto.CreateEventLog;
import dev.w0fv1.uclient.dto.CreateHttpContentLog;
import dev.w0fv1.uclient.dto.CreatePayment;
import dev.w0fv1.uclient.dto.CreateRefund;
import dev.w0fv1.uclient.dto.CreateUThread;
import dev.w0fv1.uclient.dto.CreateWebsiteUserTransferRequest;
import dev.w0fv1.uclient.dto.ManualRefundEvidence;
import dev.w0fv1.uclient.dto.PostEmailData;
import dev.w0fv1.uclient.value.PersonalMailSubmission;
import dev.w0fv1.uclient.dto.RegisterNotificationDevice;
import dev.w0fv1.uclient.dto.SaveMailbox;
import dev.w0fv1.uclient.dto.SendNotification;
import dev.w0fv1.uclient.dto.article.ArticleInput;
import dev.w0fv1.uclient.dto.rss.UserverRssArticleDetailData;
import dev.w0fv1.uclient.dto.rss.UserverRssArticleSummaryData;
import dev.w0fv1.uclient.dto.rss.UserverRssSourceData;
import dev.w0fv1.uclient.dto.user.CreateUserverUser;
import dev.w0fv1.uclient.operation.UserverAgentOperation;
import dev.w0fv1.uclient.operation.UserverApiKeyOperation;
import dev.w0fv1.uclient.operation.UserverAiOperation;
import dev.w0fv1.uclient.operation.UserverArticleOperation;
import dev.w0fv1.uclient.operation.UserverCallbackOperation;
import dev.w0fv1.uclient.operation.UserverContext;
import dev.w0fv1.uclient.operation.UserverEventLogOperation;
import dev.w0fv1.uclient.operation.UserverFileOperation;
import dev.w0fv1.uclient.operation.UserverHttpContentLogOperation;
import dev.w0fv1.uclient.operation.UserverIpdeepClient;
import dev.w0fv1.uclient.operation.UserverIpdeepOperation;
import dev.w0fv1.uclient.operation.UserverKarvlOperation;
import dev.w0fv1.uclient.operation.UserverMailOperation;
import dev.w0fv1.uclient.operation.UserverNotificationOperation;
import dev.w0fv1.uclient.operation.UserverModerationOperation;
import dev.w0fv1.uclient.operation.UserverPaymentOperation;
import dev.w0fv1.uclient.operation.UserverQuestionOperation;
import dev.w0fv1.uclient.operation.UserverRssOperation;
import dev.w0fv1.uclient.operation.UserverShortLinkOperation;
import dev.w0fv1.uclient.operation.UserverThreadOperation;
import dev.w0fv1.uclient.operation.UserverTrackingOperation;
import dev.w0fv1.uclient.operation.UserverUserOperation;
import dev.w0fv1.uclient.operation.UserverWalletOperation;
import dev.w0fv1.uclient.value.LoginData;
import dev.w0fv1.uclient.value.QrCodeOptions;
import dev.w0fv1.uclient.value.Result;
import dev.w0fv1.uclient.value.ShortLinkView;
import dev.w0fv1.uclient.value.UserverAuthorization;
import dev.w0fv1.uclient.value.UserverFileData;
import dev.w0fv1.uclient.value.UserverFileUpload;
import dev.w0fv1.uclient.value.UserverLoginData;
import dev.w0fv1.uclient.value.UserverMailMessageData;
import dev.w0fv1.uclient.value.UserverMailMicrosoftAuthorizationData;
import dev.w0fv1.uclient.value.UserverMailMicrosoftAuthorizationStartData;
import dev.w0fv1.uclient.value.UserverMailboxData;
import dev.w0fv1.uclient.value.UserverNotification;
import dev.w0fv1.uclient.value.UserverRefund;
import dev.w0fv1.uclient.value.UserverSmsMessageData;
import dev.w0fv1.uclient.value.UserverTokenAudience;
import dev.w0fv1.uclient.value.UserverUploadFileUrl;
import dev.w0fv1.uclient.value.UserverUserInfo;
import dev.w0fv1.uclient.value.UserverWalletTransferRequest;
import dev.w0fv1.uclient.value.UserverWebsitePayment;
import dev.w0fv1.uclient.value.eunm.AuthType;
import dev.w0fv1.uclient.value.eunm.Role;
import dev.w0fv1.uclient.value.ipdeep.IpdeepCredential;
import dev.w0fv1.uclient.value.karvl.KarvlLogin;
import java.time.OffsetDateTime;
import java.util.List;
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

    public UserverKarvlOperation karvl(KarvlLogin credential) {
        return new UserverKarvlOperation(context, credential);
    }

    public UserverIpdeepOperation ipdeep(IpdeepCredential credential) {
        return new UserverIpdeepOperation(context, credential);
    }

    public UserverIpdeepClient ipdeep(String key, String secret) {
        return new UserverIpdeepClient(context,
                new IpdeepCredential(key, secret));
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
