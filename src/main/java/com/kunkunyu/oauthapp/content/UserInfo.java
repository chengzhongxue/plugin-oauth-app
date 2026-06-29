package com.kunkunyu.oauthapp.content;

import lombok.Data;
import java.time.Instant;

/**
 * 用户信息模型
 */
@Data
public class UserInfo {

    private String name;  // 用户名（唯一标识）

    private String email;  // 邮箱

    private String displayName;  // 显示名称

    private String avatar;  // 头像 URL

    private Instant createdAt;

    private String url;
}
