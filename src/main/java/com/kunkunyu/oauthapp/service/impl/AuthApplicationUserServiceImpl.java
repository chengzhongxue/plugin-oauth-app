package com.kunkunyu.oauthapp.service.impl;

import com.kunkunyu.oauthapp.extension.AuthApplicationUser;
import com.kunkunyu.oauthapp.service.AuthApplicationUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;
import run.halo.app.extension.ExtensionUtil;
import run.halo.app.extension.ListOptions;
import run.halo.app.extension.ListResult;
import run.halo.app.extension.Metadata;
import run.halo.app.extension.PageRequest;
import run.halo.app.extension.PageRequestImpl;
import run.halo.app.extension.ReactiveExtensionClient;
import run.halo.app.extension.router.selector.FieldSelector;

import java.time.Duration;

import static run.halo.app.extension.index.query.Queries.and;
import static run.halo.app.extension.index.query.Queries.equal;
import static run.halo.app.extension.index.query.Queries.isNull;

@Component
@RequiredArgsConstructor
public class AuthApplicationUserServiceImpl implements AuthApplicationUserService {

    private final ReactiveExtensionClient client;


    @Override
    public Mono<AuthApplicationUser> getByClientId(String clientId, String username) {
        var listOptions = new ListOptions();
        listOptions.setFieldSelector(
            FieldSelector.of(
                and(
                    equal("clientId", clientId),
                    equal("user", username),
                    isNull("metadata.deletionTimestamp")
                )
            ));
        return client.listAll(AuthApplicationUser.class, listOptions, ExtensionUtil.defaultSort()).next();
    }

    @Override
    public Mono<AuthApplicationUser> create(String clientId, String username) {
        AuthApplicationUser authApplicationUser = new AuthApplicationUser();
        Metadata metadata = new Metadata();
        metadata.setGenerateName("auth-app-user-");
        authApplicationUser.setMetadata(metadata);
        authApplicationUser.setClientId(clientId);
        authApplicationUser.setUser(username);
        return client.create(authApplicationUser);
    }

    @Override
    public Mono<Void> deleteAll(String clientId, int batchSize) {
        final var pageRequest = PageRequestImpl.of(1, batchSize,
            Sort.by("metadata.creationTimestamp", "metadata.name"));
        // forever loop first page until no more to delete
        return listByClientId(clientId, pageRequest)
            .flatMap(page -> Flux.fromIterable(page.getItems())
                .flatMap(this::deleteWithRetry)
                .then(page.hasNext() ? deleteAll(clientId, batchSize) : Mono.empty())
            );
    }

    Mono<ListResult<AuthApplicationUser>> listByClientId(String clientId, PageRequest pageRequest) {
        var listOptions = new ListOptions();
        FieldSelector fieldSelector = FieldSelector.of(
            and(equal("clientId", clientId),
                isNull("metadata.deletionTimestamp"))
        );
        listOptions.setFieldSelector(fieldSelector);
        return client.listBy(AuthApplicationUser.class,listOptions, pageRequest);
    }

    private Mono<AuthApplicationUser> deleteWithRetry(AuthApplicationUser authApplicationUser) {
        return client.delete(authApplicationUser)
            .onErrorResume(OptimisticLockingFailureException.class,
                e -> attemptToDelete(authApplicationUser.getMetadata().getName()));
    }

    private Mono<AuthApplicationUser> attemptToDelete(String name) {
        return Mono.defer(() -> client.fetch(AuthApplicationUser.class, name)
                .flatMap(client::delete)
            )
            .retryWhen(Retry.backoff(8, Duration.ofMillis(100))
                .filter(OptimisticLockingFailureException.class::isInstance));
    }

}
