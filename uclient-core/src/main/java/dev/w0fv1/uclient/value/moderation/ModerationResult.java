package dev.w0fv1.uclient.value.moderation;

import java.util.List;

public record ModerationResult(int index, ModerationRisk riskLevel, List<String> labels, String error) {
    public boolean isViolation(ModerationRisk threshold) {
        return error == null && riskLevel != null && riskLevel != ModerationRisk.NONE && riskLevel.compareTo(threshold) >= 0;
    }
}
