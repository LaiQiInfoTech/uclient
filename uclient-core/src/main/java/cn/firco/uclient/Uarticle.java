package cn.firco.uclient;

import cn.firco.uclient.dto.article.ArticleInput;
import cn.firco.uclient.operation.UserverArticleOperation;
import cn.firco.uclient.value.article.ArticleView;

public final class Uarticle {
    private final UserverArticleOperation operations;
    private final String uuid;

    Uarticle(UserverArticleOperation operations, String uuid) {
        if (uuid == null || uuid.isBlank()) throw new IllegalArgumentException("Invalid uuid");
        this.operations = operations;
        this.uuid = uuid;
    }

    public String uuid() {
        return uuid;
    }

    public ArticleView update(ArticleInput input) {
        return operations.save(uuid, input).orThrow(UserverException::new);
    }

    public void delete() {
        operations.delete(uuid).orThrow(UserverException::new);
    }
}
