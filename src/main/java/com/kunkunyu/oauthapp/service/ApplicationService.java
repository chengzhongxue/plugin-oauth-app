package com.kunkunyu.oauthapp.service;

import com.kunkunyu.oauthapp.content.ApplicationRequest;
import com.kunkunyu.oauthapp.extension.Application;
import com.kunkunyu.oauthapp.query.ApplicationQuery;
import reactor.core.publisher.Mono;
import run.halo.app.extension.ListResult;

public interface ApplicationService {

    Mono<ListResult<Application>> listApplication(ApplicationQuery query);

    Mono<Application> getByName(String name);

    Mono<Application> getByClientId(String clientId);

    Mono<Application> createApplication(ApplicationRequest applicationRequest);

    Mono<Application> updateApplication(Application application);

    Mono<Application> deleteApplication(Application application);

    Mono<Application> generateNewClientSecret(String name);
}
