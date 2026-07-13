package dev.w0fv1.uclient.value.eunm;

import java.util.HashMap;
import java.util.Map;

public enum Gender {
    UNKNOWN("不愿透露"),
    MALE("男性"),
    FEMALE("女性"),
    NON_BINARY("非二元性别"),
    TRANSGENDER("跨性别"),
    AGENDER("无性别"),
    OTHER("其他"),
    PREFER_NOT_TO_SAY("不愿透露");

    private final String text;

    private static final Map<String, Gender> DESCRIPTION_MAP = new HashMap<>();

    static {
        for (Gender gender : Gender.values()) {
            DESCRIPTION_MAP.put(gender.getText().toLowerCase(), gender);
        }
    }

    Gender(String description) {
        this.text = description;
    }

    public String getText() {
        return text;
    }

    public static Gender fromDescription(String description) {
        if (description == null) {
            return OTHER;
        }
        Gender gender = DESCRIPTION_MAP.get(description.toLowerCase());
        return gender != null ? gender : OTHER;
    }
}




