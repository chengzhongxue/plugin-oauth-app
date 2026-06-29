package com.kunkunyu.oauthapp;


import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import run.halo.app.extension.ExtensionClient;
import run.halo.app.extension.ExtensionUtil;
import run.halo.app.extension.controller.Controller;
import run.halo.app.extension.controller.ControllerBuilder;
import run.halo.app.extension.controller.Reconciler;
import run.halo.app.extension.controller.RequeueException;
import run.halo.app.security.PersonalAccessToken;
import java.time.Duration;
import java.time.Instant;

@Slf4j
@Component
@AllArgsConstructor
public class PersonalAccessTokenReconciler implements Reconciler<Reconciler.Request> {


    private final ExtensionClient client;

    @Override
    public Result reconcile(Request request) {
        
        client.fetch(PersonalAccessToken.class, request.name())
            .ifPresent(accessToken -> {
                if (ExtensionUtil.isDeleted(accessToken)) {
                    return;
                }

                var spec = accessToken.getSpec();
                String name = spec.getName();
                if (name.equals("OAutUserInfo")) {
                    Instant expiresAt = spec.getExpiresAt();
                    if (expiresAt == null) {
                        log.warn("PersonalAccessToken {} 没有设置过期时间", request.name());
                        return;
                    }
                    
                    Instant now = Instant.now();
                    if (now.isAfter(expiresAt)) {
                        // 已过期，删除 accessToken
                        log.info("PersonalAccessToken {} 已过期，删除中... (过期时间: {})", request.name(), expiresAt);
                        client.delete(accessToken);
                    } else {
                        // 未过期，计算剩余时间后重新排队检查
                        Duration remaining = Duration.between(now, expiresAt).plusSeconds(1);
                        log.debug("PersonalAccessToken {} 未过期，{}秒后重新检查", request.name(), remaining.getSeconds());
                        throw new RequeueException(Result.requeue(remaining));
                    }
                }
            });
        
        return Result.doNotRetry();
    }
    

    @Override
    public Controller setupWith(ControllerBuilder builder) {
        return builder
            .extension(new PersonalAccessToken())
            .build();
    }
}
