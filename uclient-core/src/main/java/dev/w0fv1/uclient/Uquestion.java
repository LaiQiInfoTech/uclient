package dev.w0fv1.uclient;

import dev.w0fv1.uclient.operation.UserverQuestionOperation;
import dev.w0fv1.uclient.value.question.QuestionView;

public final class Uquestion {
    private final UserverQuestionOperation operations;
    private final String uuid;

    Uquestion(UserverQuestionOperation operations, String uuid) {
        if (uuid == null || uuid.isBlank()) throw new IllegalArgumentException("Invalid uuid");
        this.operations = operations;
        this.uuid = uuid;
    }

    public String uuid() {
        return uuid;
    }

    public QuestionView details() {
        return operations.get(uuid).orThrow(UserverException::new);
    }

    public QuestionView answer(String answer) {
        return operations.answer(uuid, answer).orThrow(UserverException::new);
    }
}
