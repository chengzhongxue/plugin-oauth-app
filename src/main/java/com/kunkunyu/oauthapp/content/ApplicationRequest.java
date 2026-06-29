package com.kunkunyu.oauthapp.content;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import static io.swagger.v3.oas.annotations.media.Schema.RequiredMode.REQUIRED;

@Data
public class ApplicationRequest {

    @Schema(requiredMode = REQUIRED, description = "应用名称")
    private String displayName;

    @Schema(requiredMode = REQUIRED, description = "应用主页")
    private String website;

    @Schema(description = "应用描述")
    private String description;

    @Schema(requiredMode = REQUIRED, description = "回调地址")
    private String redirectUri;
}
