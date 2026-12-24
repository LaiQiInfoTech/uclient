package cn.firco.uclient;

import cn.firco.uclient.operation.UserverFileOperation;
import cn.firco.uclient.value.UserverFileData;

public final class Ufile {
    private final UserverFileOperation files;
    private final UserverFileData data;

    Ufile(UserverFileOperation files, UserverFileData data) {
        this.files = files;
        this.data = data;
    }

    public UserverFileData data() {
        return data;
    }

    public void delete() {
        files.deleteWebsiteFile(data.id(), data.url()).orThrow(UserverException::new);
    }
}
