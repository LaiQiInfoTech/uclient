package cn.firco.uclient.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import cn.firco.uclient.value.eunm.Status;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ForwardSourceRuleDto {
    @NotBlank
    private String name;

    private String ruleRegex;

    @NotBlank
    private String url;

    private String headersTemplate;

    private String bodyTemplate;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Status status;
}
