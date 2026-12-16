package dev.w0fv1.uclient.value.moderation;

import java.util.List;

public record ModerationRequest(ModerationKind kind, List<String> items, String businessId) {}
