package com.kunkunyu.oauthapp.content;

import com.kunkunyu.oauthapp.extension.Application;
import lombok.Builder;
import lombok.Value;


@Value
@Builder
public class ApplicationVo {

    String displayName;

    String website;

    String description;

    public static ApplicationVo from(Application application) {
        var spec = application.getSpec();
        return ApplicationVo.builder()
            .displayName(spec.getDisplayName())
            .description(spec.getDescription())
            .website(spec.getWebsite())
            .build();
    }
}
