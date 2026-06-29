package com.kunkunyu.oauthapp.service.impl;

import com.kunkunyu.oauthapp.content.ApplicationRequest;
import com.kunkunyu.oauthapp.extension.Application;
import com.kunkunyu.oauthapp.query.ApplicationQuery;
import com.kunkunyu.oauthapp.service.ApplicationService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebInputException;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;
import run.halo.app.extension.ExtensionUtil;
import run.halo.app.extension.ListOptions;
import run.halo.app.extension.ListResult;
import run.halo.app.extension.Metadata;
import run.halo.app.extension.ReactiveExtensionClient;
import run.halo.app.extension.router.selector.FieldSelector;
import java.security.Principal;
import java.time.Duration;
import java.util.UUID;
import java.util.Base64;

import static run.halo.app.extension.index.query.Queries.and;
import static run.halo.app.extension.index.query.Queries.equal;
import static run.halo.app.extension.index.query.Queries.isNull;

@Component
@RequiredArgsConstructor
public class ApplicationServiceImpl implements ApplicationService {

    private final ReactiveExtensionClient client;

    @Override
    public Mono<ListResult<Application>> listApplication(ApplicationQuery query) {
        return client.listBy(Application.class, query.toListOptions(),query.toPageRequest());
    }

    @Override
    public Mono<Application> getByName(String name) {
        return client.get(Application.class, name);
    }

    @Override
    public Mono<Application> getByClientId(String clientId) {
        var listOptions = new ListOptions();
        listOptions.setFieldSelector(
            FieldSelector.of(
                and(
                    equal("spec.clientId", clientId),
                    isNull("metadata.deletionTimestamp")
                )
            ));
        return client.listAll(Application.class, listOptions, ExtensionUtil.defaultSort()).take(1L).next();
    }

    @Override
    public Mono<Application> createApplication(ApplicationRequest applicationRequest) {
        return getContextUsername()
            .map(username -> {
                Application application = new Application();
                Metadata metadata = new Metadata();
                metadata.setGenerateName("app-");
                application.setMetadata(metadata);
                var spec = new Application.ApplicationSpec();
                spec.setOwner(username);
                spec.setDisplayName(applicationRequest.getDisplayName());
                spec.setDescription(applicationRequest.getDescription());
                spec.setWebsite(applicationRequest.getWebsite());
                spec.setRedirectUri(applicationRequest.getRedirectUri());
                spec.setClientId(generateUUID(20));
                spec.setClientSecret(generateUUID(32));
                application.setSpec(spec);
                return application;
            })
            .flatMap(client::create)
            .retryWhen(Retry.backoff(5, Duration.ofMillis(100))
                .filter(OptimisticLockingFailureException.class::isInstance));
    }

    @Override
    public Mono<Application> updateApplication(Application application) {
        return client.update(application);
    }

    @Override
    public Mono<Application> deleteApplication(Application application) {
        return client.delete(application);
    }

    @Override
    public Mono<Application> generateNewClientSecret(String name) {
        return getByName(name)
            .flatMap(application -> {
                application.getSpec().setClientSecret(generateUUID(32));
                return updateApplication(application);
            });
    }

    protected Mono<String> getContextUsername() {
        return ReactiveSecurityContextHolder.getContext()
            .map(SecurityContext::getAuthentication)
            .map(Principal::getName);
    }

    /**
     * 生成唯一的 Client Id
     */
    private String generateUUID(Integer  length) {
        return Base64.getUrlEncoder().withoutPadding()
            .encodeToString(UUID.randomUUID().toString().getBytes())
            .substring(0, length);
    }
}
