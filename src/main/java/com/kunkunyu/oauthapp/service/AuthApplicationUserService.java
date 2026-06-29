package com.kunkunyu.oauthapp.service;


import com.kunkunyu.oauthapp.extension.AuthApplicationUser;
import reactor.core.publisher.Mono;

public interface AuthApplicationUserService {

    Mono<AuthApplicationUser> getByClientId(String clientId, String username);

    Mono<AuthApplicationUser> create(String clientId, String username);

    Mono<Void> deleteAll(String clientId, int batchSize);
}
