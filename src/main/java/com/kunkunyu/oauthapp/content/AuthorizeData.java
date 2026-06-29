package com.kunkunyu.oauthapp.content;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AuthorizeData {

    @NotBlank
    private String clientId;

    private String state;

    @NotBlank
    private Boolean approve;

    private String redirectUri;

}
