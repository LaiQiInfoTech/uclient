package dev.w0fv1.uclient.operation;

import dev.w0fv1.uclient.dto.PostEmailData;
import dev.w0fv1.uclient.dto.PersonalEmailRequest;
import dev.w0fv1.uclient.value.PersonalMailSubmission;
import dev.w0fv1.uclient.dto.SaveMailbox;
import dev.w0fv1.uclient.value.Result;
import dev.w0fv1.uclient.value.UserverMailData;
import dev.w0fv1.uclient.value.UserverMailMicrosoftAuthorizationData;
import dev.w0fv1.uclient.value.UserverMailMicrosoftAuthorizationStartData;
import dev.w0fv1.uclient.value.UserverMailboxData;
import dev.w0fv1.uclient.value.UserverWebsiteCredential;

import java.util.List;
import java.util.Objects;

public class UserverMailOperation {
    private final UserverContext context;

    public UserverMailOperation(UserverContext context) {
        this.context = context;
    }

    public Result<Void> sendMail(PostEmailData emailData) {
        UserverWebsiteCredential credential = context.websiteCredential();
        return context.userverApiClient().sendMail(
                credential.getId(), context.authHeaders(), emailData).toResult("发送邮件");
    }

    public Result<PersonalMailSubmission> sendPersonalMail(String accessId, PostEmailData emailData) {
        UserverWebsiteCredential credential = context.websiteCredential();
        return context.userverApiClient().sendPersonalMail(
                credential.getId(), context.authHeaders(), new PersonalEmailRequest(accessId, emailData))
                .requireData("发送个人通知邮件");
    }

    public Result<List<UserverMailboxData>> listMailbox() {
        UserverWebsiteCredential credential = context.websiteCredential();
        return context.userverApiClient().listMailbox(
                credential.getId(), context.authHeaders()).dataOrElse("获取邮箱列表", List.of());
    }

    public Result<UserverMailboxData> saveMailbox(SaveMailbox mailbox) {
        UserverWebsiteCredential credential = context.websiteCredential();
        return context.userverApiClient().saveMailbox(
                credential.getId(), context.authHeaders(), mailbox).requireData("保存邮箱");
    }

    public Result<Integer> syncMailbox(Long mailboxId) {
        UserverWebsiteCredential credential = context.websiteCredential();
        return context.userverApiClient().syncMailbox(
                credential.getId(), mailboxId, context.authHeaders()).requireData("同步邮箱");
    }

    public Result<Void> deleteMailbox(Long mailboxId) {
        UserverWebsiteCredential credential = context.websiteCredential();
        return context.userverApiClient().deleteMailbox(
                credential.getId(), mailboxId, context.authHeaders()).toResult("删除邮箱");
    }

    public Result<Void> testMailboxSmtp(Long mailboxId) {
        UserverWebsiteCredential credential = context.websiteCredential();
        return context.userverApiClient().testMailboxSmtp(
                credential.getId(), mailboxId, context.authHeaders()).toResult("测试SMTP");
    }

    public Result<Void> testMailboxImap(Long mailboxId) {
        UserverWebsiteCredential credential = context.websiteCredential();
        return context.userverApiClient().testMailboxImap(
                credential.getId(), mailboxId, context.authHeaders()).toResult("测试IMAP");
    }

    public Result<List<UserverMailData>> listMailboxMail(Long mailboxId, Integer limit) {
        UserverWebsiteCredential credential = context.websiteCredential();
        return context.userverApiClient().listMailboxMail(
                credential.getId(), mailboxId, context.authHeaders(), Objects.requireNonNullElse(limit, 50)).dataOrElse("获取收件列表", List.of());
    }

    public Result<UserverMailMicrosoftAuthorizationData> getMailboxMicrosoftAuthorization(Long mailboxId) {
        UserverWebsiteCredential credential = context.websiteCredential();
        return context.userverApiClient().getMailboxMicrosoftAuthorization(
                credential.getId(), mailboxId, context.authHeaders()).requireData("读取Microsoft授权");
    }

    public Result<UserverMailMicrosoftAuthorizationStartData> startMailboxMicrosoftAuthorization(Long mailboxId) {
        UserverWebsiteCredential credential = context.websiteCredential();
        return context.userverApiClient().startMailboxMicrosoftAuthorization(
                credential.getId(), mailboxId, context.authHeaders()).requireData("开始Microsoft授权");
    }

    public Result<Void> completeMailboxMicrosoftAuthorization(Long mailboxId) {
        UserverWebsiteCredential credential = context.websiteCredential();
        return context.userverApiClient().completeMailboxMicrosoftAuthorization(
                credential.getId(), mailboxId, context.authHeaders()).toResult("完成Microsoft授权");
    }

    public Result<Void> clearMailboxMicrosoftAuthorization(Long mailboxId) {
        UserverWebsiteCredential credential = context.websiteCredential();
        return context.userverApiClient().clearMailboxMicrosoftAuthorization(
                credential.getId(), mailboxId, context.authHeaders()).toResult("清除Microsoft授权");
    }

}
