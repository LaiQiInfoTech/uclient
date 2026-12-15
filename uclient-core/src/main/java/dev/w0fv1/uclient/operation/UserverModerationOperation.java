package dev.w0fv1.uclient.operation;

import dev.w0fv1.uclient.value.Result;
import dev.w0fv1.uclient.value.moderation.ModerationCompleted;
import dev.w0fv1.uclient.value.moderation.ModerationKind;
import dev.w0fv1.uclient.value.moderation.ModerationRequest;
import dev.w0fv1.uclient.value.moderation.ModerationResult;
import dev.w0fv1.uclient.value.moderation.ModerationRisk;

import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;

public final class UserverModerationOperation {
    private final UserverContext context;
    private final List<Listener> listeners = new CopyOnWriteArrayList<>();

    public UserverModerationOperation(UserverContext context) {
        this.context = context;
    }

    public Result<List<ModerationResult>> check(ModerationKind kind, List<String> items) {
        return context.userverApiClient().checkModeration(context.websiteCredential().getId(), context.authHeaders(),
                new ModerationRequest(kind, items, null)).toResult("审核内容");
    }

    public Result<UUID> push(ModerationKind kind, List<String> items, String businessId) {
        return context.userverApiClient().pushModeration(context.websiteCredential().getId(), context.authHeaders(),
                new ModerationRequest(kind, items, businessId)).toResult("提交审核");
    }

    public AutoCloseable listen(ModerationRisk threshold,
                                BiConsumer<ModerationCompleted, ModerationResult> onViolation,
                                BiConsumer<ModerationCompleted, ModerationResult> onPass,
                                BiConsumer<ModerationCompleted, ModerationResult> onFailure) {
        Listener listener = new Listener(Objects.requireNonNull(threshold), Objects.requireNonNull(onViolation),
                Objects.requireNonNull(onPass), Objects.requireNonNull(onFailure));
        listeners.add(listener);
        return () -> listeners.remove(listener);
    }

    public Result<Void> deliver(ModerationCompleted event) {
        List<Listener> subscribers = List.copyOf(listeners);
        if (subscribers.isEmpty()) {
            return Result.fail("No moderation listeners registered");
        }
        RuntimeException failed = null;
        for (Listener listener : subscribers) {
            for (ModerationResult item : event.results()) {
                try {
                    if (item.error() != null || item.riskLevel() == null) {
                        listener.onFailure().accept(event, item);
                    } else if (item.isViolation(listener.threshold())) {
                        listener.onViolation().accept(event, item);
                    } else {
                        listener.onPass().accept(event, item);
                    }
                } catch (RuntimeException failure) {
                    failed = failure;
                }
            }
        }
        if (failed != null) {
            throw failed;
        }
        return Result.success();
    }

    private record Listener(ModerationRisk threshold,
                            BiConsumer<ModerationCompleted, ModerationResult> onViolation,
                            BiConsumer<ModerationCompleted, ModerationResult> onPass,
                            BiConsumer<ModerationCompleted, ModerationResult> onFailure) {}
}
