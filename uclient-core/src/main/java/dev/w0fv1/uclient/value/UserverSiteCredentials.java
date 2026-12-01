package dev.w0fv1.uclient.value;

import java.io.Serializable;
import org.apache.commons.lang3.StringUtils;

public record UserverSiteCredentials(UserverWebsiteCredential websiteCredential, String userTokenSecret)
        implements Serializable {
    public UserverSiteCredentials {
        userTokenSecret = StringUtils.trimToNull(userTokenSecret);
        if (websiteCredential == null || !websiteCredential.isValid() || userTokenSecret == null) {
            throw new IllegalArgumentException("Userver site credentials are incomplete");
        }
    }

    @Override
    public String toString() {
        return "UserverSiteCredentials[redacted]";
    }
}
