package cn.firco.uclient.value;

import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

public record QrCodeOptions(Style style, Background background, String foregroundRgb, String backgroundRgb) {
    private static final Pattern RGB = Pattern.compile("#?[0-9A-Fa-f]{6}");
    public static final QrCodeOptions DEFAULT = new QrCodeOptions(Style.A2, Background.OPAQUE);

    public QrCodeOptions(Style style, Background background) {
        this(style, background, null, null);
    }

    public QrCodeOptions {
        Objects.requireNonNull(style);
        Objects.requireNonNull(background);
        foregroundRgb = rgb("foreground", foregroundRgb);
        backgroundRgb = rgb("background", backgroundRgb);
        if (backgroundRgb != null && background == Background.TRANSPARENT) {
            throw new IllegalArgumentException("透明背景不能同时指定 RGB 颜色");
        }
    }

    public static QrCodeOptions withColors(Style style, String foreground, String background) {
        if (Background.TRANSPARENT.apiValue().equals(background)) {
            return new QrCodeOptions(style, Background.TRANSPARENT, foreground, null);
        }
        String backgroundRgb = Background.OPAQUE.apiValue().equals(background) ? null : background;
        return new QrCodeOptions(style, Background.OPAQUE, foreground, backgroundRgb);
    }

    private static String rgb(String name, String value) {
        if (value == null || value.isEmpty()) {
            return null;
        }
        if (!RGB.matcher(value).matches()) {
            throw new IllegalArgumentException(name + " 颜色应为六位十六进制 RGB，例如 #421875");
        }
        return value.replace("#", "").toLowerCase(Locale.ROOT);
    }

    public enum Style {
        A1, A2;

        public String apiValue() {
            return name().toLowerCase(Locale.ROOT);
        }

        public static Style fromApiValue(String value) {
            for (Style style : values()) {
                if (style.apiValue().equals(value)) {
                    return style;
                }
            }
            throw new IllegalArgumentException("`style` 只支持 a1 或 a2");
        }
    }

    public enum Background {
        OPAQUE, TRANSPARENT;

        public String apiValue() {
            return name().toLowerCase(Locale.ROOT);
        }
    }
}
