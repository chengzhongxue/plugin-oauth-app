package com.kunkunyu.oauthapp;
import com.kunkunyu.oauthapp.extension.Application;
import com.kunkunyu.oauthapp.service.AuthApplicationUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import run.halo.app.extension.ExtensionClient;
import run.halo.app.extension.ExtensionUtil;
import run.halo.app.extension.controller.Controller;
import run.halo.app.extension.controller.ControllerBuilder;
import run.halo.app.extension.controller.Reconciler;
import java.time.Duration;

/**
 * Reconciler for {@link Application}.
 *
 */
@Component
@RequiredArgsConstructor
public class ApplicationReconciler implements Reconciler<Reconciler.Request> {

    public static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(10);

    private final ExtensionClient client;

    private final AuthApplicationUserService authApplicationUserService;


    @Override
    public Result reconcile(Request request) {
        client.fetch(Application.class, request.name())
            .ifPresent(application -> {
                if (ExtensionUtil.isDeleted(application)) {
                    cleanUpResources(application);
                    return;
                }
            });
        return Result.doNotRetry();
    }

    private void cleanUpResources(Application application) {
        // 清空 用户授权
        authApplicationUserService.deleteAll(application.getSpec().getClientId(), 200).block(DEFAULT_TIMEOUT);
    }

    @Override
    public Controller setupWith(ControllerBuilder builder) {
        return builder
            .extension(new Application())
            .build();
    }
}
