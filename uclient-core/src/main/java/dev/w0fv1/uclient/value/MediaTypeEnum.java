package dev.w0fv1.uclient.value;

import okhttp3.MediaType;

public enum MediaTypeEnum {
    JSON(MediaType.get("application/json; charset=utf-8"));

    private final MediaType mediaType;

    MediaTypeEnum(MediaType mediaType) {
        this.mediaType = mediaType;
    }

    public MediaType getMediaType() {
        return mediaType;
    }
}



