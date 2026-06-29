package com.kunkunyu.oauthapp.query;

import io.swagger.v3.oas.annotations.enums.ParameterIn;
import org.apache.commons.lang3.StringUtils;
import org.springdoc.core.fn.builders.operation.Builder;
import org.springframework.lang.Nullable;
import org.springframework.web.reactive.function.server.ServerRequest;
import run.halo.app.extension.ListOptions;
import run.halo.app.extension.router.IListRequest;
import run.halo.app.extension.router.SortableRequest;

import java.util.Optional;

import static org.springdoc.core.fn.builders.parameter.Builder.parameterBuilder;
import static run.halo.app.extension.index.query.Queries.contains;
import static run.halo.app.extension.index.query.Queries.equal;
import static run.halo.app.extension.index.query.Queries.or;
import static run.halo.app.extension.router.QueryParamBuildUtil.sortParameter;

public class ApplicationQuery extends SortableRequest {

    private final String username;

    public ApplicationQuery(ServerRequest request) {
        this(request, null);
    }

    public ApplicationQuery(ServerRequest request, @Nullable String username) {
        super(request.exchange());
        this.username = username;
    }


    @Nullable
    public String getKeyword() {
        return queryParams.getFirst("keyword");
    }

    public ListOptions toListOptions() {

        var builder = ListOptions.builder(super.toListOptions());
        Optional.ofNullable(getKeyword())
            .filter(StringUtils::isNotBlank)
            .ifPresent(keyword -> builder.andQuery(or(
                contains("spec.owner", keyword),
                equal("spec.clientId", keyword),
                contains("spec.displayName", keyword),
                contains("spec.website", keyword)
            )));

        Optional.ofNullable(username)
            .filter(StringUtils::isNotBlank)
            .ifPresent(username -> builder.andQuery(
                equal("spec.owner", username)
            ));

        return builder.build();
    }

    public static void buildParameters(Builder builder) {
        IListRequest.buildParameters(builder);
        builder.parameter(sortParameter())
            .parameter(parameterBuilder()
                .in(ParameterIn.QUERY)
                .name("keyword")
                .description("Applications filtered by keyword.")
                .implementation(String.class)
                .required(false));
    }
}