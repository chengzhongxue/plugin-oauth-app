package com.kunkunyu.oauthapp.content;

import lombok.Data;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 认证 Token 请求模型
 */
@Data
public class AuthTokenRequest {

    @JsonProperty("grant_type")
    private String grantType;  // authorization_code

    private String code;  // 授权码

    @JsonProperty("redirect_uri")
    private String redirectUri;  // 回调地址

    @JsonProperty("client_id")
    private String clientId;  // 客户端 ID
}
