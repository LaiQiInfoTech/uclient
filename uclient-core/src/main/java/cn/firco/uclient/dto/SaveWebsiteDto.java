package cn.firco.uclient.dto;

import cn.firco.uclient.value.WebsitePushMode;
import cn.firco.uclient.value.eunm.Status;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;
import java.util.List;

@Data
@ToString
@NoArgsConstructor
public class SaveWebsiteDto {
    private Long id;
    private String key;
    private String title;
    private String description;
    private String logoUrl;
    private String accessTokenSecret;
    private String domain;
    private List<String> allowedRedirectOrigins;
    private String userAgreementUrl;
    private String userPrivacyPolicyUrl;
    private String callbackPathPrefix;
    private WebsitePushMode pushMode;
    private Status status;
}
