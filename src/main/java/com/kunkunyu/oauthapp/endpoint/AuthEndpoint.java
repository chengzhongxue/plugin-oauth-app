package com.kunkunyu.oauthapp.endpoint;

import com.kunkunyu.oauthapp.content.UserInfo;
import com.kunkunyu.oauthapp.service.AuthService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springdoc.webflux.core.fn.SpringdocRouteBuilder;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Mono;
import run.halo.app.core.extension.endpoint.CustomEndpoint;
import run.halo.app.core.user.service.UserService;
import run.halo.app.extension.GroupVersion;

import java.security.Principal;
import java.util.Map;

import static org.springdoc.core.fn.builders.apiresponse.Builder.responseBuilder;

@Slf4j
@Component
@RequiredArgsConstructor
public class AuthEndpoint implements CustomEndpoint {

    private final AuthService authService;

    private final UserService userService;

    @Override
    public RouterFunction<ServerResponse> endpoint() {
        final var tag = "api.oauthapp.kunkunyu.com/v1alpha1/Oauth";
        return SpringdocRouteBuilder.route()
            .POST("oauth/-/token", this::loginOauthToken, builder -> {
                    builder.operationId("LoginOauthToken")
                        .description("登录认证令牌")
                        .tag(tag);
                }
            )
            .GET("user", this::getUser, builder -> {
                    builder.operationId("GetUser")
                        .description("获取用户信息")
                        .tag(tag)
                        .response(responseBuilder()
                            .implementation(UserInfo.class)
                        );
                }
            )
            .build();
    }


    Mono<ServerResponse> loginOauthToken(ServerRequest request) {

        return request.formData()
            .flatMap(formData -> {
                // 从表单数据中获取参数
                String code = formData.getFirst("code");
                String grantType = formData.getFirst("grant_type");
                String redirectUri = formData.getFirst("redirect_uri");

                // 验证必要参数
                if (code == null || code.isEmpty()) {
                    return buildErrorResponse("invalid_request", "missing authorization code");
                }

                // 验证授权码是否存在
                var authCodeInfo = authService.getAuthCodeInfo(code);
                if (authCodeInfo == null) {
                    return buildErrorResponse("invalid_request", "the authorization code is invalid or has expired");
                }

                // 验证回调地址匹配
                if (!authCodeInfo.getRedirectUri().equals(redirectUri)) {
                    return buildErrorResponse("invalid_request", "the callback address does not match");
                }


                return authService.createPersonalAccessToken(authCodeInfo.getUsername())
                    .flatMap(accessToken -> {
                        // 生成 access token
                        Map<String, Object> response = Map.of(
                            "access_token", accessToken,
                            "token_type", "Bearer",
                            "expires_in", 3,
                            "scope", "user_info"
                        );

                        authService.removeAuthCodeInfo(code);

                        return ServerResponse.ok()
                            .header("Content-Type", "application/json;charset=UTF-8")
                            .header("Cache-Control", "no-store")
                            .header("Pragma", "no-cache")
                            .bodyValue(response);
                    });

            })
            .switchIfEmpty(Mono.defer(() -> {
                return buildErrorResponse("invalid_request", "empty request body");
            }))
            .onErrorResume(e -> {
                log.error("处理 token 请求失败: {}", e.getMessage(), e);
                return ServerResponse.status(400)
                    .header("Content-Type", "application/json;charset=UTF-8")
                    .bodyValue(Map.of(
                        "error", "server_error",
                        "error_description", e.getMessage() != null ? e.getMessage() : "unknown error"
                    ));
            });
    }

    Mono<ServerResponse> getUser(ServerRequest request) {
        return getContextUsername()
            .flatMap(username -> {
                return userService.getUser(username)
                    .map(user -> {
                        UserInfo userInfo = new UserInfo();
                        userInfo.setName(username);
                        userInfo.setDisplayName(user.getSpec().getDisplayName());
                        userInfo.setAvatar(user.getSpec().getAvatar());
                        userInfo.setEmail(user.getSpec().getEmail());
                        userInfo.setCreatedAt(user.getSpec().getRegisteredAt());
                        if (user.getStatus() != null) {
                            userInfo.setUrl(user.getStatus().getPermalink());
                        }
                        return userInfo;
                    })
                    .flatMap(userInfo -> ServerResponse.ok().bodyValue(userInfo))
                    .switchIfEmpty(Mono.defer(() -> 
                        buildErrorResponse("invalid_request", "user not found")
                    ));
            });
    }

    protected Mono<String> getContextUsername() {
        return ReactiveSecurityContextHolder.getContext()
            .map(SecurityContext::getAuthentication)
            .map(Principal::getName);
    }

    /**
     * 构建 OAuth 2.0 错误响应
     * @param error 错误类型（如 invalid_request, invalid_grant 等）
     * @param errorDescription 错误描述
     * @return 错误响应 Mono
     */
    private Mono<ServerResponse> buildErrorResponse(String error, String errorDescription) {
        return ServerResponse.status(400)
            .header("Content-Type", "application/json;charset=UTF-8")
            .bodyValue(Map.of(
                "error", error,
                "error_description", errorDescription
            ));
    }

    @Override
    public GroupVersion groupVersion() {
        return GroupVersion.parseAPIVersion("api.oauthapp.kunkunyu.com/v1alpha1");
    }
}
