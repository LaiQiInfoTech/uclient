package dev.w0fv1.uclient.operation;

import dev.w0fv1.uclient.value.Result;
import dev.w0fv1.uclient.value.UserverAiConnection;
import dev.w0fv1.uclient.value.UserverAiUsage;
import dev.w0fv1.uclient.value.AiModel;
import dev.w0fv1.uclient.value.AiModelList;
import dev.w0fv1.uclient.value.AiCapability;
import dev.w0fv1.uclient.value.AiGeneration;
import dev.w0fv1.uclient.dto.AiGenerationRequest;
import java.util.List;
import java.util.Map;
import java.util.Base64;

import java.time.YearMonth;
import java.time.ZoneId;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public final class UserverAiOperation {
    private final UserverContext context;
    private final List<Consumer<AiGeneration>> listeners = new CopyOnWriteArrayList<>();

    public UserverAiOperation(UserverContext context) {
        this.context = Objects.requireNonNull(context);
    }

    public Result<UserverAiConnection> connection() {
        return context.userverApiClient().getAiConnection(context.websiteCredential().getId(), context.authHeaders())
                .requireData("获取站点 AI 连接配置");
    }

    public Result<UserverAiUsage> usage() {
        return usage(null);
    }

    public Result<UserverAiUsage> usageThisMonth() {
        return usage(YearMonth.now(ZoneId.of("Asia/Shanghai")));
    }

    public Result<UserverAiUsage> usage(YearMonth month) {
        return context.userverApiClient().getAiUsage(context.websiteCredential().getId(), context.authHeaders(), month)
                .requireData("查询站点 AI 用量");
    }

    public Result<List<AiModel>> models() {
        return models(null);
    }

    public Result<List<AiModel>> models(AiCapability capability) {
        Result<AiModelList> result = context.userverApiClient().getAiModels(context.authHeaders()).requireData("获取 AI 模型");
        if (result.isFailed()) {
            return result.toType();
        }
        return Result.success(result.getData().data().stream()
                .filter(model -> capability == null || model.type() == capability).toList());
    }

    public Result<AiGeneration> generate(AiGenerationRequest request) {
        return context.userverApiClient().generateAi(context.authHeaders(), request).requireData("提交 AI 生成");
    }

    public Result<AiGeneration> getGeneration(String id) {
        return context.userverApiClient().getAiGeneration(context.authHeaders(), id).requireData("查询 AI 生成");
    }

    public Result<AiGeneration> cancelGeneration(String id) {
        return context.userverApiClient().cancelAiGeneration(context.authHeaders(), id).requireData("取消 AI 生成");
    }

    public AutoCloseable listen(Consumer<AiGeneration> listener) {
        listeners.add(Objects.requireNonNull(listener));
        return () -> listeners.remove(listener);
    }

    public Result<Void> deliver(AiGeneration generation) {
        List<Consumer<AiGeneration>> subscribers = List.copyOf(listeners);
        if (subscribers.isEmpty()) {
            return Result.fail("No AI generation listeners registered");
        }
        RuntimeException failure = null;
        for (Consumer<AiGeneration> listener : subscribers) {
            try {
                listener.accept(generation);
            } catch (RuntimeException exception) {
                failure = exception;
            }
        }
        if (failure != null) {
            throw failure;
        }
        return Result.success();
    }
    public Text text() {
        return new Text();
    }

    public Image image() {
        return new Image();
    }

    public Video video() {
        return new Video();
    }

    public Audio audio() {
        return new Audio();
    }

    public Search search() {
        return new Search();
    }

    public final class Text {
        public Result<AiGeneration> generate(AiGenerationRequest request) {
            return UserverAiOperation.this.generate(request);
        }
    }

    public final class Image {
        public Result<AiGeneration> generate(String model, String prompt, int width, int height) {
            return UserverAiOperation.this.generate(new AiGenerationRequest(model,
                    Map.of("prompt", prompt, "width", width, "height", height)));
        }
    }

    public final class Video {
        public Result<AiGeneration> generate(String model, String prompt, int width, int height, int seconds) {
            return UserverAiOperation.this.generate(new AiGenerationRequest(model,
                    Map.of("prompt", prompt, "width", width, "height", height, "seconds", seconds)));
        }
    }

    public final class Audio {
        public Result<AiGeneration> speech(String model, String text, String voice) {
            return UserverAiOperation.this.generate(new AiGenerationRequest(model, Map.of("text", text, "voice", voice)));
        }

        public Result<AiGeneration> cloneVoice(String model, String filename, byte[] audio) {
            return UserverAiOperation.this.generate(new AiGenerationRequest(model,
                    Map.of("filename", filename, "audioBase64", Base64.getEncoder().encodeToString(audio))));
        }
    }

    public final class Search {
        public Result<AiGeneration> search(String model, String query, int count) {
            return UserverAiOperation.this.generate(new AiGenerationRequest(model, Map.of("query", query, "count", count)));
        }
    }
}
