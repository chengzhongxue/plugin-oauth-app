package com.kunkunyu.oauthapp.service;

import com.kunkunyu.oauthapp.service.impl.AuthServiceImpl;
import reactor.core.publisher.Mono;

/**
 * 认证服务接口
 */
public interface AuthService {

    Mono<String> createPersonalAccessToken(String username);

    /**
     * 生成授权码
     *
     * @param username        用户名
     * @param applicationName 应用名称
     * @param redirectUri     回调地址
     * @return 授权码
     */
    String generateAuthorizationCode(String username, String applicationName, String redirectUri);


    AuthServiceImpl.AuthCodeInfo getAuthCodeInfo(String code);

    public void removeAuthCodeInfo(String code);
}
