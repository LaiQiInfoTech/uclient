package dev.w0fv1.uclient.value.eunm;

public enum Status {
    PREVIEW("用户不可见, 在预览界面管理员可见"),
    NORMAL("该状态将导致数据处于正常工作状态"),
    HIDDEN("该状态将导致数据隐藏,对用户不可见"),
    BANNED("该状态将导致数据对用户可见,并且显示封禁状态"),
    DELETED("该状态将导致数据被删除,会带来一系列后果!请尽量使用HIDDEN代替.");

    public final String description;

    Status(String description) {
        this.description = description;
    }

    public Boolean isNormal() {
        return this == NORMAL;
    }

    public Boolean isNonNormal() {
        return this != NORMAL;
    }

    public Boolean isNonPreview() {
        return this != PREVIEW;
    }

    public Boolean isBanned() {
        return this == BANNED;
    }

    public Boolean isRecHidden() {
        return this != NORMAL;
    }

    public boolean isDeleted() {
        return this == DELETED;
    }
}




