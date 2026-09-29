package dev.w0fv1.uclient.operation;

import dev.w0fv1.uclient.dto.CreateUThread;
import dev.w0fv1.uclient.dto.CreateDirectUThread;
import dev.w0fv1.uclient.dto.CreateUThreadMessage;
import dev.w0fv1.uclient.dto.CreateUThreadSection;
import dev.w0fv1.uclient.dto.UpdateUThread;
import dev.w0fv1.uclient.dto.UpdateUThreadSection;
import dev.w0fv1.uclient.value.Result;
import dev.w0fv1.uclient.value.UThreadAiteUserData;
import dev.w0fv1.uclient.value.UThreadData;
import dev.w0fv1.uclient.value.UThreadInboxData;
import dev.w0fv1.uclient.value.UThreadMessageData;
import dev.w0fv1.uclient.value.UThreadMessageLikeState;
import dev.w0fv1.uclient.value.UThreadMessagePage;
import dev.w0fv1.uclient.value.UThreadMessageSlice;
import dev.w0fv1.uclient.value.UThreadPage;
import dev.w0fv1.uclient.value.UThreadSectionData;
import dev.w0fv1.uclient.value.UThreadSectionPage;
import dev.w0fv1.uclient.value.UserverWebsiteCredential;
import dev.w0fv1.uclient.value.eunm.Status;

import java.util.List;
import java.util.Objects;

public class UserverThreadOperation {
    private final UserverContext context;

    public UserverThreadOperation(UserverContext context) {
        this.context = context;
    }

    public Result<dev.w0fv1.uclient.value.UThreadSubscription> getUThreadSubscription(String threadUuid, String userAccessId, String agentUuid) {
        return context.userverApiClient().getUThreadSubscription(context.websiteCredential().getId(),
                context.authHeaders(), threadUuid, userAccessId, agentUuid).requireData("创建主题监听链接");
    }

    public Result<UThreadPage> listUThread(Integer page, Integer size) {
        return listUThread(null, page, size);
    }

    public Result<UThreadPage> listUThread(String sectionUuid, Integer page, Integer size) {
        UserverWebsiteCredential credential = context.websiteCredential();
        return context.userverApiClient().listUThread(
                credential.getId(), context.authHeaders(), sectionUuid, Objects.requireNonNullElse(page, 0), Objects.requireNonNullElse(size, 20)).requireData("查询主题");
    }

    public Result<UThreadPage> listUThreadByStatus(Status status, Integer page, Integer size) {
        UserverWebsiteCredential credential = context.websiteCredential();
        if (status == null) {
            return Result.fail("状态不能为空");
        }
        return context.userverApiClient().listUThreadByStatus(
                credential.getId(), context.authHeaders(), status, Objects.requireNonNullElse(page, 0), Objects.requireNonNullElse(size, 20)).requireData("查询主题");
    }

    public Result<UThreadMessagePage> listUThreadMessageByStatus(Status status, Integer page, Integer size) {
        UserverWebsiteCredential credential = context.websiteCredential();
        if (status == null) {
            return Result.fail("状态不能为空");
        }
        return context.userverApiClient().listUThreadMessageByStatus(
                credential.getId(), context.authHeaders(), status, Objects.requireNonNullElse(page, 0), Objects.requireNonNullElse(size, 20)).requireData("查询回复");
    }

    public Result<UThreadSectionPage> listUThreadSection(Integer page, Integer size) {
        UserverWebsiteCredential credential = context.websiteCredential();
        return context.userverApiClient().listUThreadSection(
                credential.getId(), context.authHeaders(), Objects.requireNonNullElse(page, 0), Objects.requireNonNullElse(size, 100)).requireData("查询主题分区");
    }

    public Result<UThreadSectionData> createUThreadSection(CreateUThreadSection create) {
        UserverWebsiteCredential credential = context.websiteCredential();
        return context.userverApiClient().createUThreadSection(
                credential.getId(), context.authHeaders(), create).requireData("创建主题分区");
    }

    public Result<UThreadSectionData> updateUThreadSection(String uuid, UpdateUThreadSection update) {
        UserverWebsiteCredential credential = context.websiteCredential();
        return context.userverApiClient().updateUThreadSection(
                credential.getId(), context.authHeaders(), uuid, update).requireData("更新主题分区");
    }

    public Result<UThreadData> createUThread(CreateUThread create) {
        UserverWebsiteCredential credential = context.websiteCredential();
        if (create == null) {
            return Result.fail("主题不能为空");
        }
        return context.userverApiClient().createUThread(
                credential.getId(), context.authHeaders(), create).requireData("创建主题");
    }

    public Result<UThreadData> createDirectUThread(CreateDirectUThread create) {
        UserverWebsiteCredential credential = context.websiteCredential();
        if (create == null) {
            return Result.fail("私聊主题不能为空");
        }
        return context.userverApiClient().createDirectUThread(
                credential.getId(), context.authHeaders(), create).requireData("创建私聊主题");
    }

    public Result<List<UThreadInboxData>> listDirectUThreadInbox(String accessId) {
        UserverWebsiteCredential credential = context.websiteCredential();
        if (accessId == null || accessId.isBlank()) {
            return Result.fail("用户不能为空");
        }
        return context.userverApiClient().listDirectUThreadInbox(
                credential.getId(), context.authHeaders(), accessId).dataOrElse("查询私聊", List.of());
    }

    public Result<Void> markUThreadRead(String threadUuid, String accessId) {
        UserverWebsiteCredential credential = context.websiteCredential();
        return context.userverApiClient().markUThreadRead(
                credential.getId(), context.authHeaders(), threadUuid, accessId).toResult("标记主题已读");
    }

    public Result<UThreadData> closeUThread(String threadUuid) {
        UserverWebsiteCredential credential = context.websiteCredential();
        return context.userverApiClient().closeUThread(
                credential.getId(), context.authHeaders(), threadUuid).requireData("关闭主题");
    }

    public Result<UThreadData> getUThread(String uuid) {
        UserverWebsiteCredential credential = context.websiteCredential();
        return context.userverApiClient().getUThread(
                credential.getId(), context.authHeaders(), uuid).requireData("读取主题");
    }

    public Result<UThreadData> updateUThread(String uuid, UpdateUThread update) {
        UserverWebsiteCredential credential = context.websiteCredential();
        if (update == null) {
            return Result.fail("主题更新内容不能为空");
        }
        return context.userverApiClient().updateUThread(
                credential.getId(), context.authHeaders(), uuid, update).requireData("更新主题");
    }

    public Result<UThreadMessagePage> listUThreadMessage(String threadUuid, Integer page, Integer size) {
        return listUThreadMessage(threadUuid, null, page, size);
    }

    public Result<UThreadMessagePage> listUThreadMessage(String threadUuid, String viewerAccessId, Integer page, Integer size) {
        UserverWebsiteCredential credential = context.websiteCredential();
        return context.userverApiClient().listUThreadMessage(
                credential.getId(), context.authHeaders(), threadUuid, viewerAccessId, Objects.requireNonNullElse(page, 0), Objects.requireNonNullElse(size, 50)).requireData("查询回复");
    }

    public Result<UThreadMessageData> createUThreadMessage(String threadUuid, CreateUThreadMessage create) {
        UserverWebsiteCredential credential = context.websiteCredential();
        if (create == null) {
            return Result.fail("回复不能为空");
        }
        return context.userverApiClient().createUThreadMessage(
                credential.getId(), context.authHeaders(), threadUuid, create).requireData("创建回复");
    }

    public Result<UThreadMessageLikeState> setUThreadMessageLike(
            String threadUuid,
            String messageUuid,
            String accessId,
            boolean liked
    ) {
        UserverWebsiteCredential credential = context.websiteCredential();
        return context.userverApiClient().setUThreadMessageLike(
                credential.getId(), context.authHeaders(), threadUuid, messageUuid, accessId, liked)
                .requireData(liked ? "点赞回复" : "取消回复点赞");
    }

    public Result<UThreadMessageData> updateUThreadMessageStatus(String messageUuid, Status status) {
        UserverWebsiteCredential credential = context.websiteCredential();
        if (status == null) {
            return Result.fail("状态不能为空");
        }
        return context.userverApiClient().updateUThreadMessageStatus(
                credential.getId(), context.authHeaders(), messageUuid, status).requireData("更新回复");
    }

    public Result<List<UThreadAiteUserData>> listUThreadAiteUser(String threadUuid) {
        UserverWebsiteCredential credential = context.websiteCredential();
        return context.userverApiClient().listUThreadAiteUser(
                credential.getId(), context.authHeaders(), threadUuid).dataOrElse("查询可艾特用户", List.of());
    }

    public Result<UThreadMessageSlice> listDirectUThreadMessages(String threadUuid, String accessId, String before, int limit) {
        return context.userverApiClient().listDirectUThreadMessages(context.websiteCredential().getId(),
                context.authHeaders(), threadUuid, accessId, before, limit).requireData("读取私聊历史");
    }

    public Result<Void> markUThreadReadThrough(String threadUuid, String accessId, String messageUuid) {
        return context.userverApiClient().markUThreadReadThrough(context.websiteCredential().getId(),
                context.authHeaders(), threadUuid, accessId, messageUuid).toResult("确认会话已读位置");
    }
}