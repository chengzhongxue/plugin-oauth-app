package com.kunkunyu.oauthapp.extension;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import run.halo.app.extension.AbstractExtension;
import run.halo.app.extension.GVK;

import static io.swagger.v3.oas.annotations.media.Schema.RequiredMode.REQUIRED;


/**
 * 应用
 *
 */
@Data
@ToString(callSuper = true)
@GVK(group = "oauthapp.kunkunyu.com", version = "v1alpha1",
    kind = Application.KIND, plural = "applications", singular = "application")
@EqualsAndHashCode(callSuper = true)
public class Application extends AbstractExtension {

    public static final String KIND = "Application";

    @Schema(requiredMode = REQUIRED)
    private ApplicationSpec spec;

    @Data
    public static class ApplicationSpec {

        @Schema()
        private String owner;

        @Schema(requiredMode = REQUIRED, description = "客户端 ID")
        private String clientId;

        @Schema(requiredMode = REQUIRED, description = "客户端 密钥")
        private String clientSecret;

        @Schema(requiredMode = REQUIRED, description = "应用名称")
        private String displayName;

        @Schema(requiredMode = REQUIRED, description = "应用主页")
        private String website;

        @Schema(description = "应用描述")
        private String description;

        @Schema(requiredMode = REQUIRED, description = "回调地址")
        private String redirectUri;
    }

}
