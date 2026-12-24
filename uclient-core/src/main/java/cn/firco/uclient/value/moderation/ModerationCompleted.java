package cn.firco.uclient.value.moderation;

import java.util.List;
import java.util.UUID;

public record ModerationCompleted(UUID jobId, String businessId, ModerationKind kind, List<ModerationResult> results) {}
