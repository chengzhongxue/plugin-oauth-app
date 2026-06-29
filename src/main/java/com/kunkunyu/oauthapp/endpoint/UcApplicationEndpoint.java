package com.kunkunyu.oauthapp.endpoint;


import static org.springdoc.core.fn.builders.apiresponse.Builder.responseBuilder;
import static org.springdoc.core.fn.builders.content.Builder.contentBuilder;
import static org.springdoc.core.fn.builders.parameter.Builder.parameterBuilder;
import static org.springdoc.core.fn.builders.requestbody.Builder.requestBodyBuilder;

import com.kunkunyu.oauthapp.content.ApplicationRequest;
import com.kunkunyu.oauthapp.exception.NotFoundException;
import com.kunkunyu.oauthapp.extension.Application;
import com.kunkunyu.oauthapp.query.ApplicationQuery;
import com.kunkunyu.oauthapp.service.ApplicationService;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springdoc.core.fn.builders.schema.Builder;
import org.springdoc.webflux.core.fn.SpringdocRouteBuilder;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import org.springframework.web.server.ServerWebInputException;
import reactor.core.publisher.Mono;
import run.halo.app.core.extension.endpoint.CustomEndpoint;
import run.halo.app.extension.GroupVersion;
import run.halo.app.extension.ListResult;

@Slf4j
@Component
@RequiredArgsConstructor
public class UcApplicationEndpoint implements CustomEndpoint {

    private final ApplicationService applicationService;

    @Override
    public RouterFunction<ServerResponse> endpoint() {
        final var tag = "uc.api.oauthapp.kunkunyu.com/v1alpha1/Application";
        var namePathParam = parameterBuilder().name("name")
            .in(ParameterIn.PATH)
            .required(true)
            .implementation(String.class);
        return SpringdocRouteBuilder.route()
            .GET("applications", this::listMyApplication, builder -> {
                    builder.operationId("ListMyApplications")
                        .tag(tag)
                        .description("分页查询我的应用列表")
                        .response(
                            responseBuilder()
                                .implementation(ListResult.generateGenericClass(Application.class))
                        );
                    ApplicationQuery.buildParameters(builder);
                }
            )
            .POST("applications", this::createMyApplication,
                builder -> builder.operationId("CreateMyApplication")
                    .tag(tag)
                    .description("新建我的应用")
                    .requestBody(requestBodyBuilder()
                        .required(true)
                        .content(contentBuilder()
                            .mediaType(MediaType.APPLICATION_JSON_VALUE)
                            .schema(Builder.schemaBuilder()
                                .implementation(ApplicationRequest.class))
                        ))
                    .response(responseBuilder()
                        .implementation(Application.class))
            )
            .PUT("applications/{name}",this::updateMyApplication,builder -> {
                builder.operationId("UpdateMyApplication")
                    .tag(tag)
                    .description("编辑我的应用")
                    .parameter(namePathParam)
                    .requestBody(requestBodyBuilder()
                        .required(true)
                        .content(contentBuilder()
                            .mediaType(MediaType.APPLICATION_JSON_VALUE)
                            .schema(Builder.schemaBuilder()
                                .implementation(ApplicationRequest.class))
                        ))
                    .response(
                        responseBuilder()
                            .implementation(Application.class)
                    );
            })
            .DELETE("applications/{name}", this::deleteMyApplication, builder ->
                builder.operationId("DeleteMyApplication")
                    .tag(tag)
                    .description("删除我的应用")
                    .parameter(namePathParam)
                    .response(responseBuilder().implementation(Application.class))
            )
            .build();
    }


    Mono<ServerResponse> listMyApplication(ServerRequest request) {
        return getContextUsername()
            .map(username -> new ApplicationQuery(request, username))
            .flatMap(applicationService::listApplication)
            .flatMap(applications -> ServerResponse.ok().bodyValue(applications));
    }

    Mono<ServerResponse> createMyApplication(ServerRequest request) {
        var applicationMono = request.bodyToMono(ApplicationRequest.class)
            .switchIfEmpty(Mono.error(() -> new ServerWebInputException("Request body is empty")));


        return applicationMono
            .flatMap(applicationService::createApplication)
            .flatMap(application -> ServerResponse.ok().bodyValue(application));
    }

    Mono<ServerResponse> updateMyApplication(ServerRequest request) {
        var name = request.pathVariable("name");
        var applicationMono = request.bodyToMono(ApplicationRequest.class)
            .switchIfEmpty(Mono.error(() -> new ServerWebInputException("Request body required.")));


        return getApplication(name)
            .flatMap(oldApplication -> applicationMono
                .map(applicationRequest -> {
                    var oldSpec = oldApplication.getSpec();
                    oldSpec.setDisplayName(applicationRequest.getDisplayName());
                    oldSpec.setDescription(applicationRequest.getDescription());
                    oldSpec.setWebsite(applicationRequest.getWebsite());
                    oldSpec.setRedirectUri(applicationRequest.getRedirectUri());
                    return oldApplication;
                })
            ).flatMap(applicationService::updateApplication)
            .flatMap(application -> ServerResponse.ok().bodyValue(application));
    }

    Mono<ServerResponse> deleteMyApplication(ServerRequest request) {
        var name = request.pathVariable("name");
        return getApplication(name)
            .flatMap(applicationService::deleteApplication)
            .flatMap(application -> ServerResponse.ok().bodyValue(application));
    }

    private Mono<Application> getApplication(String name) {
        return getContextUsername()
            .flatMap(username -> applicationService.getByName(name)
                .filter(application -> Objects.equals(username, application.getSpec().getOwner()))
                .switchIfEmpty(
                    Mono.error(() -> new NotFoundException("应用不存在或者已删除."))
                )
            );
    }

    private Mono<String> getContextUsername() {
        return ReactiveSecurityContextHolder.getContext()
            .map(SecurityContext::getAuthentication)
            .map(Authentication::getName);
    }


    @Override
    public GroupVersion groupVersion() {
        return GroupVersion.parseAPIVersion("uc.api.oauthapp.kunkunyu.com/v1alpha1");
    }
}
