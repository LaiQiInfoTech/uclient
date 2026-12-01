package dev.w0fv1.uclient.dto.question;

public record QuestionInput(String question, String key) {
    public QuestionInput(String question) {
        this(question, null);
    }
}
