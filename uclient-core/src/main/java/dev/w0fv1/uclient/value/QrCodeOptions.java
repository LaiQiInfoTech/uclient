package dev.w0fv1.uclient.value;

import java.util.Objects;

public record QrCodeOptions(Style style, Background background) {
    public static final QrCodeOptions DEFAULT = new QrCodeOptions(Style.A2, Background.OPAQUE);

    public QrCodeOptions {
        Objects.requireNonNull(style);
        Objects.requireNonNull(background);
    }

    public enum Style { A1, A2 }
    public enum Background { OPAQUE, TRANSPARENT }
}
