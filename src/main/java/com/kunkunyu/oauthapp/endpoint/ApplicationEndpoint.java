package com.kunkunyu.oauthapp.endpoint;

import com.kunkunyu.oauthapp.content.ApplicationRequest;
import com.kunkunyu.oauthapp.extension.Application;
import com.kunkunyu.oauthapp.query.ApplicationQuery;
import com.kunkunyu.oauthapp.service.ApplicationService;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springdoc.core.fn.builders.schema.Builder;
import org.springdoc.webflux.core.fn.SpringdocRouteBuilder;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import org.springframework.web.server.ServerWebInputException;
import reactor.core.publisher.Mono;
import run.halo.app.core.extension.endpoint.CustomEndpoint;
import run.halo.app.extension.GroupVersion;
import run.halo.app.extension.ListResult;

import static org.springdoc.core.fn.builders.apiresponse.Builder.responseBuilder;
import static org.springdoc.core.fn.builders.content.Builder.contentBuilder;
import static org.springdoc.core.fn.builders.parameter.Builder.parameterBuilder;
import static org.springdoc.core.fn.builders.requestbody.Builder.requestBodyBuilder;


@Slf4j
@Component
@RequiredArgsConstructor
public class ApplicationEndpoint implements CustomEndpoint {

    private final ApplicationService applicationService;

    @Override
    public RouterFunction<ServerResponse> endpoint() {
        final var tag = "console.api.oauthapp.kunkunyu.com/v1alpha1/Application";
        var namePathParam = parameterBuilder().name("name")
            .in(ParameterIn.PATH)
            .required(true)
            .implementation(String.class);
        return SpringdocRouteBuilder.route()
            .GET("applications", this::listApplication, builder -> {
                    builder.operationId("ListApplications")
                        .description("分页查询应用")
                        .tag(tag)
                        .response(
                            responseBuilder()
                                .implementation(ListResult.generateGenericClass(Application.class))
                        );
                   ApplicationQuery.buildParameters(builder);
                }
            )
            .POST("applications", this::createApplication, builder -> {
                    builder.operationId("CreateApplication")
                        .description("创建应用")
                        .tag(tag)
                        .requestBody(requestBodyBuilder()
                            .required(true)
                            .content(contentBuilder()
                                .mediaType(MediaType.APPLICATION_JSON_VALUE)
                                .schema(Builder.schemaBuilder()
                                    .implementation(ApplicationRequest.class))
                            ))
                        .response(responseBuilder()
                            .implementation(Application.class)
                        );
                }
            )
            .PUT("applications/{name}", this::updateApplication, builder -> {
                    builder.operationId("UpdateApplication")
                        .description("编辑应用")
                        .tag(tag)
                        .parameter(namePathParam)
                        .requestBody(requestBodyBuilder()
                            .required(true)
                            .content(contentBuilder()
                                .mediaType(MediaType.APPLICATION_JSON_VALUE)
                                .schema(Builder.schemaBuilder()
                                    .implementation(ApplicationRequest.class))
                            ))
                        .response(responseBuilder()
                            .implementation(Application.class)
                        );
                }
            )
            .POST("applications/{name}/generate-new-client-secret", this::generateNewClientSecret, builder -> {
                    builder.operationId("GenerateNewClientSecret")
                        .description("生成一个新的客户端密钥")
                        .tag(tag)
                        .parameter(namePathParam)
                        .requestBody(requestBodyBuilder()
                            .required(true)
                            .content(contentBuilder()
                                .mediaType(MediaType.APPLICATION_JSON_VALUE)
                                .schema(Builder.schemaBuilder()
                                    .implementation(ApplicationRequest.class))
                            ))
                        .response(responseBuilder()
                            .implementation(Application.class)
                        );
                }
            )
            .build();
    }

    Mono<ServerResponse> listApplication(ServerRequest request) {
        var query = new ApplicationQuery(request);
        return applicationService.listApplication(query)
            .flatMap(applications -> ServerResponse.ok().bodyValue(applications));
    }

    Mono<ServerResponse> createApplication(ServerRequest request) {
        var applicationMono = request.bodyToMono(ApplicationRequest.class)
            .switchIfEmpty(Mono.error(() -> new ServerWebInputException("Request body is empty")));
        return applicationMono
            .flatMap(applicationService::createApplication)
            .flatMap(application -> ServerResponse.ok().bodyValue(application));
    }

    Mono<ServerResponse> updateApplication(ServerRequest request) {
        var name = request.pathVariable("name");
        var applicationMono = request.bodyToMono(ApplicationRequest.class)
            .switchIfEmpty(Mono.error(() -> new ServerWebInputException("Request body is empty")));

        return applicationService.getByName(name)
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

    Mono<ServerResponse> generateNewClientSecret(ServerRequest request) {
        var name = request.pathVariable("name");
        return applicationService.generateNewClientSecret(name)
            .flatMap(application -> ServerResponse.ok().bodyValue(application));
    }

    @Override
    public GroupVersion groupVersion() {
        return GroupVersion.parseAPIVersion("console.api.oauthapp.kunkunyu.com/v1alpha1");
    }
}
