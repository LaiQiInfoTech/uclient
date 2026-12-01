package dev.w0fv1.uclient.value.question;

import java.time.OffsetDateTime;

public record QuestionView(String uuid, String question, String answer, OffsetDateTime createdTime,
                           OffsetDateTime answeredTime, String answerUrl, String key, OffsetDateTime updatedTime) {
    public QuestionView(String uuid, String question, String answer, OffsetDateTime createdTime,
                        OffsetDateTime answeredTime, String answerUrl) {
        this(uuid, question, answer, createdTime, answeredTime, answerUrl, null, null);
    }
}
