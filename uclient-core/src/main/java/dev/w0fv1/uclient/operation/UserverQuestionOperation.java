package dev.w0fv1.uclient.operation;

import dev.w0fv1.uclient.dto.question.AnswerInput;
import dev.w0fv1.uclient.dto.question.QuestionInput;
import dev.w0fv1.uclient.value.Result;
import dev.w0fv1.uclient.value.question.QuestionView;

public class UserverQuestionOperation {
    private final UserverContext context;

    public UserverQuestionOperation(UserverContext context) {
        this.context = context;
    }

    public Result<QuestionView> create(String question) {
        return create(question, null);
    }

    public Result<QuestionView> create(String question, String key) {
        return context.userverApiClient().createQuestion(context.websiteCredential().getId(), context.authHeaders(),
                new QuestionInput(question, key)).requireData("创建问题");
    }

    public Result<QuestionView> get(String uuid) {
        return context.userverApiClient().getQuestion(context.websiteCredential().getId(), context.authHeaders(),
                uuid).requireData("读取问题");
    }

    public Result<QuestionView> answer(String uuid, String answer) {
        return context.userverApiClient().answerQuestion(context.websiteCredential().getId(), context.authHeaders(),
                uuid, new AnswerInput(answer)).requireData("提交回答");
    }
}
