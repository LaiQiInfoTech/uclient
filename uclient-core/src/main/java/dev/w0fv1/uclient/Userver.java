package dev.w0fv1.uclient;

import dev.w0fv1.uclient.operation.UserverNotificationOperation;
import dev.w0fv1.uclient.dto.SendNotification;
import dev.w0fv1.uclient.dto.RegisterNotificationDevice;
import dev.w0fv1.uclient.value.UserverNotification;
import java.util.UUID;

import dev.w0fv1.uclient.authorizer.AccessAuth;
import dev.w0fv1.uclient.client.UserverApiClient;
import dev.w0fv1.uclient.dto.CreateEventLog;
import dev.w0fv1.uclient.dto.CreateHttpContentLog;
import dev.w0fv1.uclient.dto.CreatePayment;
import dev.w0fv1.uclient.dto.CreateRefund;
import dev.w0fv1.uclient.dto.CreateUThread;
import dev.w0fv1.uclient.dto.CreateDirectUThread;
import dev.w0fv1.uclient.dto.CreateUThreadSection;
import dev.w0fv1.uclient.dto.CreateUThreadMessage;
import dev.w0fv1.uclient.dto.PostEmailData;
import dev.w0fv1.uclient.dto.SaveMailbox;
import dev.w0fv1.uclient.dto.UpdateUThread;
import dev.w0fv1.uclient.dto.UpdateUThreadSection;
import dev.w0fv1.uclient.dto.rss.UserverRssArticleDetailData;
import dev.w0fv1.uclient.dto.rss.UserverRssArticleSummaryData;
import dev.w0fv1.uclient.dto.rss.UserverRssSourceData;
import dev.w0fv1.uclient.dto.user.CreateUserverUser;
import dev.w0fv1.uclient.operation.UserverCallbackOperation;
import dev.w0fv1.uclient.operation.UserverApiKeyOperation;
import dev.w0fv1.uclient.operation.UserverContext;
import dev.w0fv1.uclient.operation.UserverEventLogOperation;
import dev.w0fv1.uclient.operation.UserverHttpContentLogOperation;
import dev.w0fv1.uclient.operation.UserverFileOperation;
import dev.w0fv1.uclient.operation.UserverMailOperation;
import dev.w0fv1.uclient.operation.UserverPaymentOperation;
import dev.w0fv1.uclient.operation.UserverRssOperation;
import dev.w0fv1.uclient.operation.UserverThreadOperation;
import dev.w0fv1.uclient.operation.UserverTrackingOperation;
import dev.w0fv1.uclient.operation.UserverUserOperation;
import dev.w0fv1.uclient.operation.UserverWalletOperation;
import dev.w0fv1.uclient.value.LoginData;
import dev.w0fv1.uclient.value.Result;
import dev.w0fv1.uclient.value.UThreadAiteUserData;
import dev.w0fv1.uclient.value.UThreadSectionData;
import dev.w0fv1.uclient.value.UThreadSectionPage;
import dev.w0fv1.uclient.value.UThreadData;
import dev.w0fv1.uclient.value.UThreadInboxData;
import dev.w0fv1.uclient.value.UThreadMessageData;
import dev.w0fv1.uclient.value.UThreadMessageLikeState;
import dev.w0fv1.uclient.value.UThreadMessagePage;
import dev.w0fv1.uclient.value.UThreadMessageSlice;
import dev.w0fv1.uclient.value.UThreadPage;
import dev.w0fv1.uclient.value.UserverAuthorization;
import dev.w0fv1.uclient.value.UserverFileUpload;
import dev.w0fv1.uclient.value.UserverFileData;
import dev.w0fv1.uclient.value.UserverLoginData;
import dev.w0fv1.uclient.value.UserverMailData;
import dev.w0fv1.uclient.value.UserverMailMessageData;
import dev.w0fv1.uclient.value.UserverMailMicrosoftAuthorizationData;
import dev.w0fv1.uclient.value.UserverMailMicrosoftAuthorizationStartData;
import dev.w0fv1.uclient.value.UserverMailboxData;
import dev.w0fv1.uclient.value.UserverSmsMessageData;
import dev.w0fv1.uclient.value.UserverUploadFileUrl;
import dev.w0fv1.uclient.value.UserverUserInfo;
import dev.w0fv1.uclient.value.UserverWebsitePayment;
import dev.w0fv1.uclient.value.UserverWallet;
import dev.w0fv1.uclient.value.UserverWalletTransactionPage;
import dev.w0fv1.uclient.value.UserverWalletTransferRequest;
import dev.w0fv1.uclient.dto.CreateWebsiteUserTransferRequest;
import dev.w0fv1.uclient.dto.CreateWebsiteCashout;
import dev.w0fv1.uclient.value.UserverCashout;
import dev.w0fv1.uclient.value.UserverCashoutPage;
import dev.w0fv1.uclient.value.eunm.AuthType;
import dev.w0fv1.uclient.value.eunm.Status;

import java.time.OffsetDateTime;
import java.util.List;

public class Userver {
    private final UserverContext context;

    public dev.w0fv1.uclient.operation.UserverKarvlOperation karvl(dev.w0fv1.uclient.value.karvl.KarvlLogin credential) {
        return new dev.w0fv1.uclient.operation.UserverKarvlOperation(context, credential);
    }

    public dev.w0fv1.uclient.operation.UserverIpdeepOperation ipdeep(dev.w0fv1.uclient.value.ipdeep.IpdeepCredential credential) {
        return new dev.w0fv1.uclient.operation.UserverIpdeepOperation(context, credential);
    }

    public dev.w0fv1.uclient.operation.UserverIpdeepClient ipdeep(String key, String secret) {
        return new dev.w0fv1.uclient.operation.UserverIpdeepClient(context,
                new dev.w0fv1.uclient.value.ipdeep.IpdeepCredential(key, secret));
    }

    public UserverConfig config() {
        return context.userverConfig();
    }

    public static String userInfoCacheName(String siteName) {
        return cacheName(siteName, "user-info");
    }

    public static String responseAttachmentCacheName(String siteName) {
        return cacheName(siteName, "response-attachment");
    }

    private static String cacheName(String siteName, String key) {
        String name = siteName == null ? null : siteName.trim();
        if (name == null || name.isEmpty() || !name.matches("[a-z][a-z0-9-]*")) {
            throw new IllegalArgumentException("site name is invalid");
        }
        return name + ".userver." + key;
    }

    private final dev.w0fv1.uclient.operation.UserverAgentOperation agentOperation;

    public dev.w0fv1.uclient.operation.UserverAgentOperation agents() {
        return agentOperation;
    }

    private final UserverNotificationOperation notificationOperation;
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
    private final dev.w0fv1.uclient.operation.UserverQuestionOperation questionOperation;
    private final dev.w0fv1.uclient.operation.UserverArticleOperation articleOperation;
    private final UserverWalletOperation walletOperation;
    private final UserverApiKeyOperation apiKeyOperation;

    public Userver(UserverConfig userverConfig) {
        this(userverConfig, new UserverApiClient(userverConfig));
    }

    public Userver(UserverConfig userverConfig, UserverApiClient userverApiClient) {
        this.context = new UserverContext(userverConfig, userverApiClient);
        this.agentOperation = new dev.w0fv1.uclient.operation.UserverAgentOperation(context);
        this.notificationOperation = new UserverNotificationOperation(context);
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
        this.questionOperation = new dev.w0fv1.uclient.operation.UserverQuestionOperation(context);
        this.articleOperation = new dev.w0fv1.uclient.operation.UserverArticleOperation(context);
        this.walletOperation = new UserverWalletOperation(context);
        this.apiKeyOperation = new UserverApiKeyOperation(context);
    }

    public UserverApiKeyOperation keys() {
        return apiKeyOperation;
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

    public dev.w0fv1.uclient.operation.UserverQuestionOperation question() { return questionOperation; }

    public dev.w0fv1.uclient.operation.UserverArticleOperation article() { return articleOperation; }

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

    public Result<Void> sendMail(PostEmailData emailData) {
        return mailOperation.sendMail(emailData);
    }

    public Result<List<UserverMailboxData>> listMailbox() {
        return mailOperation.listMailbox();
    }

    public Result<UserverMailboxData> saveMailbox(SaveMailbox saveMailbox) {
        return mailOperation.saveMailbox(saveMailbox);
    }

    public Result<Integer> syncMailbox(Long mailboxId) {
        return mailOperation.syncMailbox(mailboxId);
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
            java.util.Set<dev.w0fv1.uclient.value.eunm.Role> roles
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

    public Result<List<UserverMailData>> listMailboxMail(Long mailboxId, Integer limit) {
        return mailOperation.listMailboxMail(mailboxId, limit);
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

    public Result<dev.w0fv1.uclient.value.UserverRefund> refundPayment(CreateRefund createRefund) {
        return paymentOperation.refundPayment(createRefund);
    }

    public Result<dev.w0fv1.uclient.value.UserverRefund> getRefund(String requestId) {
        return paymentOperation.getRefund(requestId);
    }

    public Result<dev.w0fv1.uclient.value.UserverRefund> manualRefund(String requestId, dev.w0fv1.uclient.dto.ManualRefundEvidence evidence) {
        return paymentOperation.manualRefund(requestId, evidence);
    }

    public Result<UserverWallet> getWebsiteWallet() {
        return walletOperation.get();
    }

    public Result<UserverWalletTransactionPage> listWebsiteWalletTransactions(Long offset, Integer size) {
        return walletOperation.listTransactions(offset, size);
    }

    public Result<UserverWalletTransferRequest> createWebsiteUserTransferRequest(
            CreateWebsiteUserTransferRequest request) {
        return walletOperation.createUserTransferRequest(request);
    }

    public Result<UserverWalletTransferRequest> transferWebsiteUserRequestIfSufficient(String requestUuid) {
        return walletOperation.transferUserRequestIfSufficient(requestUuid);
    }

    public Result<UserverCashout> createWebsiteCashout(CreateWebsiteCashout request) {
        return walletOperation.createCashout(request);
    }

    public Result<UserverCashoutPage> listWebsiteCashouts(Long offset, Integer size) {
        return walletOperation.listCashouts(offset, size);
    }

    public Result<UserverWebsitePayment> createSystemPayment(CreatePayment createPayment) {
        return paymentOperation.createSystemPayment(createPayment);
    }

    public Result<dev.w0fv1.uclient.value.UThreadSubscription> getUThreadSubscription(String threadUuid, String userAccessId, String agentUuid) {
        return threadOperation.getUThreadSubscription(threadUuid, userAccessId, agentUuid);
    }

    public Result<UThreadPage> listUThread(Integer page, Integer size) {
        return threadOperation.listUThread(page, size);
    }

    public Result<UThreadPage> listUThread(String sectionUuid, Integer page, Integer size) {
        return threadOperation.listUThread(sectionUuid, page, size);
    }

    public Result<UThreadPage> listUThreadByStatus(Status status, Integer page, Integer size) {
        return threadOperation.listUThreadByStatus(status, page, size);
    }

    public Result<UThreadMessagePage> listUThreadMessageByStatus(Status status, Integer page, Integer size) {
        return threadOperation.listUThreadMessageByStatus(status, page, size);
    }

    public Result<UThreadSectionPage> listUThreadSection(Integer page, Integer size) {
        return threadOperation.listUThreadSection(page, size);
    }

    public Result<UThreadSectionData> createUThreadSection(CreateUThreadSection create) {
        return threadOperation.createUThreadSection(create);
    }

    public Result<UThreadSectionData> updateUThreadSection(String sectionUuid, UpdateUThreadSection update) {
        return threadOperation.updateUThreadSection(sectionUuid, update);
    }

    public Result<UThreadData> createUThread(CreateUThread createUThread) {
        return threadOperation.createUThread(createUThread);
    }

    public Result<UThreadData> createDirectUThread(CreateDirectUThread createUThread) {
        return threadOperation.createDirectUThread(createUThread);
    }

    public Result<List<UThreadInboxData>> listDirectUThreadInbox(String accessId) {
        return threadOperation.listDirectUThreadInbox(accessId);
    }

    public Result<Void> markUThreadRead(String threadUuid, String accessId) {
        return threadOperation.markUThreadRead(threadUuid, accessId);
    }

    public Result<UThreadData> closeUThread(String threadUuid) {
        return threadOperation.closeUThread(threadUuid);
    }

    public Result<UThreadData> getUThread(String threadUuid) {
        return threadOperation.getUThread(threadUuid);
    }

    public Result<UThreadData> updateUThread(String threadUuid, UpdateUThread updateUThread) {
        return threadOperation.updateUThread(threadUuid, updateUThread);
    }

    public Result<UThreadMessagePage> listUThreadMessage(String threadUuid, Integer page, Integer size) {
        return threadOperation.listUThreadMessage(threadUuid, page, size);
    }

    public Result<UThreadMessagePage> listUThreadMessage(String threadUuid, String viewerAccessId, Integer page, Integer size) {
        return threadOperation.listUThreadMessage(threadUuid, viewerAccessId, page, size);
    }

    public Result<UThreadMessageData> createUThreadMessage(String threadUuid, CreateUThreadMessage createUThreadMessage) {
        return threadOperation.createUThreadMessage(threadUuid, createUThreadMessage);
    }

    public Result<UThreadMessageLikeState> setUThreadMessageLike(
            String threadUuid,
            String messageUuid,
            String accessId,
            boolean liked
    ) {
        return threadOperation.setUThreadMessageLike(threadUuid, messageUuid, accessId, liked);
    }

    public Result<UThreadMessageData> updateUThreadMessageStatus(String messageUuid, Status status) {
        return threadOperation.updateUThreadMessageStatus(messageUuid, status);
    }

    public Result<List<UThreadAiteUserData>> listUThreadAiteUser(String threadUuid) {
        return threadOperation.listUThreadAiteUser(threadUuid);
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
    public Result<UThreadMessageSlice> listDirectUThreadMessages(String threadUuid, String accessId, String before, int limit) {
        return threadOperation.listDirectUThreadMessages(threadUuid, accessId, before, limit);
    }

    public Result<Void> markUThreadReadThrough(String threadUuid, String accessId, String messageUuid) {
        return threadOperation.markUThreadReadThrough(threadUuid, accessId, messageUuid);
    }
}
