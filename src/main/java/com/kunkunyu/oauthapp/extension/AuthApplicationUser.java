package com.kunkunyu.oauthapp.extension;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import run.halo.app.extension.AbstractExtension;
import run.halo.app.extension.GVK;

import static io.swagger.v3.oas.annotations.media.Schema.RequiredMode.REQUIRED;

/**
 * 授权应用用户
 *
 */
@Data
@ToString(callSuper = true)
@GVK(group = "oauthapp.kunkunyu.com", version = "v1alpha1",
    kind = AuthApplicationUser.KIND, plural = "authapplicationusers", singular = "authapplicationuser")
@EqualsAndHashCode(callSuper = true)
public class AuthApplicationUser extends AbstractExtension {

    public static final String KIND = "AuthApplicationUser";

    @Schema(requiredMode = REQUIRED, description = "客户端 ID")
    private String clientId;

    @Schema(requiredMode = REQUIRED, description = "用户")
    private String user;

}
