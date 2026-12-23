package dev.w0fv1.uclient.operation;

import dev.w0fv1.uclient.dto.AiGenerationRequest;
import dev.w0fv1.uclient.value.AiCapability;
import dev.w0fv1.uclient.value.AiGeneration;
import dev.w0fv1.uclient.value.AiModel;
import dev.w0fv1.uclient.value.AiModelList;
import dev.w0fv1.uclient.value.Result;
import dev.w0fv1.uclient.value.UserverAiConnection;
import dev.w0fv1.uclient.value.UserverAiUsage;

import java.time.YearMonth;
import java.time.ZoneId;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public final class UserverAiOperation {
    private final UserverContext context;
    private final Text text = new Text();
    private final Image image = new Image();
    private final Video video = new Video();
    private final Audio audio = new Audio();
    private final Speech speech = new Speech();
    private final Search search = new Search();

    public UserverAiOperation(UserverContext context) {
        this.context = Objects.requireNonNull(context);
    }

    public Text text() {
        return text;
    }

    public Image image() {
        return image;
    }

    public Video video() {
        return video;
    }

    public Audio audio() {
        return audio;
    }

    public Speech speech() {
        return speech;
    }

    public Search search() {
        return search;
    }

    public Result<Void> deliver(AiGeneration generation) {
        return switch (generation.type()) {
            case TEXT -> text.deliverEvent(generation);
            case IMAGE -> image.deliverEvent(generation);
            case VIDEO -> video.deliverEvent(generation);
            case AUDIO -> audio.deliverEvent(generation);
            case SPEECH -> speech.deliverEvent(generation);
            case SEARCH -> search.deliverEvent(generation);
        };
    }

    public abstract class CapabilityOperation {
        private final AiCapability capability;
        private final List<Consumer<AiGeneration>> listeners = new CopyOnWriteArrayList<>();

        private CapabilityOperation(AiCapability capability) {
            this.capability = capability;
        }

        public Result<UserverAiConnection> connection() {
            return context.userverApiClient().getAiConnection(context.websiteCredential().getId(), context.authHeaders(), capability)
                    .requireData("获取站点 AI 连接配置");
        }

        public Result<UserverAiUsage> usage() {
            return usage(null);
        }

        public Result<UserverAiUsage> usageThisMonth() {
            return usage(YearMonth.now(ZoneId.of("Asia/Shanghai")));
        }

        public Result<UserverAiUsage> usage(YearMonth month) {
            return context.userverApiClient().getAiUsage(context.websiteCredential().getId(), context.authHeaders(), capability, month)
                    .requireData("查询站点 AI 用量");
        }

        public Result<List<AiModel>> models() {
            Result<AiModelList> result = context.userverApiClient().getAiModels(context.authHeaders()).requireData("获取 AI 模型");
            if (result.isFailed()) {
                return result.toType();
            }
            return Result.success(result.getData().data().stream()
                    .filter(model -> model.type() == capability).toList());
        }

        public Result<AiGeneration> generate(AiGenerationRequest request) {
            return context.userverApiClient().generateAi(context.authHeaders(), capability, request).requireData("提交 AI 生成");
        }

        public Result<AiGeneration> getGeneration(String id) {
            return context.userverApiClient().getAiGeneration(context.authHeaders(), capability, id).requireData("查询 AI 生成");
        }

        public Result<AiGeneration> cancelGeneration(String id) {
            return context.userverApiClient().cancelAiGeneration(context.authHeaders(), capability, id).requireData("取消 AI 生成");
        }

        public AutoCloseable listen(Consumer<AiGeneration> listener) {
            listeners.add(Objects.requireNonNull(listener));
            return () -> listeners.remove(listener);
        }

        final Result<Void> deliverEvent(AiGeneration generation) {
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
    }

    public final class Text extends CapabilityOperation {
        private Text() {
            super(AiCapability.TEXT);
        }
    }

    public final class Image extends CapabilityOperation {
        private Image() {
            super(AiCapability.IMAGE);
        }

        public Result<AiGeneration> generate(String model, String prompt, int width, int height) {
            return generate(new AiGenerationRequest(model, Map.of("prompt", prompt, "width", width, "height", height)));
        }
    }

    public final class Video extends CapabilityOperation {
        private Video() {
            super(AiCapability.VIDEO);
        }

        public Result<AiGeneration> generate(String model, String prompt, int width, int height, int seconds) {
            return generate(new AiGenerationRequest(model,
                    Map.of("prompt", prompt, "width", width, "height", height, "seconds", seconds)));
        }
    }

    public final class Audio extends CapabilityOperation {
        private Audio() {
            super(AiCapability.AUDIO);
        }
    }

    public final class Speech extends CapabilityOperation {
        private Speech() {
            super(AiCapability.SPEECH);
        }

        public Result<AiGeneration> generate(String model, String text, String voice) {
            return generate(new AiGenerationRequest(model, Map.of("text", text, "voice", voice)));
        }

        public Result<AiGeneration> clone(String model, String filename, byte[] audio) {
            return generate(new AiGenerationRequest(model,
                    Map.of("filename", filename, "audioBase64", Base64.getEncoder().encodeToString(audio))));
        }
    }

    public final class Search extends CapabilityOperation {
        private Search() {
            super(AiCapability.SEARCH);
        }

        public Result<AiGeneration> generate(String model, String query, int count) {
            return generate(new AiGenerationRequest(model, Map.of("query", query, "count", count)));
        }
    }
}
