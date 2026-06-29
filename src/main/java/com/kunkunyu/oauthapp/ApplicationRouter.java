package com.kunkunyu.oauthapp;

import static org.springframework.http.MediaType.APPLICATION_FORM_URLENCODED;
import static org.springframework.web.reactive.function.server.RequestPredicates.contentType;
import static org.springframework.web.reactive.function.server.RequestPredicates.path;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import com.kunkunyu.oauthapp.content.ApplicationVo;
import com.kunkunyu.oauthapp.content.AuthorizeData;
import com.kunkunyu.oauthapp.service.ApplicationService;
import com.kunkunyu.oauthapp.service.AuthApplicationUserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationTrustResolver;
import org.springframework.security.authentication.AuthenticationTrustResolverImpl;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.HandlerFunction;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.RouterFunctions;
import org.springframework.web.reactive.function.server.ServerResponse;
import org.springframework.web.server.ServerWebInputException;
import reactor.core.publisher.Mono;
import com.kunkunyu.oauthapp.service.AuthService;
import run.halo.app.theme.TemplateNameResolver;
import run.halo.app.theme.router.ModelConst;

@Slf4j
@Component
@RequiredArgsConstructor
public class ApplicationRouter {

    private final AuthService authService;

    private final AuthenticationTrustResolver trustResolver = new AuthenticationTrustResolverImpl();

    private final ApplicationService applicationService;

    private final AuthApplicationUserService authApplicationUserService;

    private final TemplateNameResolver templateNameResolver;

    @Bean
    RouterFunction<ServerResponse> oauthAppRouterFunction() {
        return RouterFunctions.nest(path("/login/oauth/authorize"),
            RouterFunctions.route()
                .GET("", handlerAuth())
                .POST("", contentType(APPLICATION_FORM_URLENCODED), handlerApproveOrReject())
                .build()
        );
    }

    private HandlerFunction<ServerResponse> handlerAuth() {

        return request -> Mono.zip(templateNameResolver.resolveTemplateNameOrDefault(request.exchange(), "oauth-authorize"), getAuthentication())
            .flatMap(zip -> {
                String templateName = zip.getT1();
                Authentication authentication = zip.getT2();

                String clientId = request.queryParam("client_id").orElse(null);
                String redirectUri = request.queryParam("redirect_uri").orElse(null);
                String state = request.queryParam("state").orElse(null);

                if (trustResolver.isAnonymous(authentication)) {
                    // 构建登录重定向 URL，将当前请求的完整 URL 作为 redirect_uri 参数
                    String originalUrl = "/login/oauth/authorize";
                    String queryString = request.uri().getQuery();
                    if (StringUtils.isNotEmpty(queryString)) {
                        originalUrl = originalUrl + "?" + queryString;
                    }
                    // 对 redirect_uri 进行 URL 编码
                    String encodedRedirectUri = URLEncoder.encode(originalUrl, StandardCharsets.UTF_8);
                    String redirectUrl = "/login?redirect_uri=" + encodedRedirectUri;
                    return ServerResponse.status(HttpStatus.FOUND).location(URI.create(redirectUrl)).build();
                }

                if (StringUtils.isEmpty(clientId)) {
                    return Mono.error(new ServerWebInputException("client_id is empty"));
                }

                String username = authentication.getName();
                return applicationService.getByClientId(clientId)
                    .switchIfEmpty(Mono.error(() -> new ServerWebInputException("the application does not exist")))
                    .flatMap(application -> {
                        if (StringUtils.isNotEmpty(redirectUri) && !application.getSpec().getRedirectUri().equals(redirectUri)) {
                            return Mono.error(new ServerWebInputException("The redirect_uri is not associated with this application."));
                        }

                        ApplicationVo vo = ApplicationVo.from(application);
                        return authApplicationUserService.getByClientId(clientId, username)
                            .flatMap(authApplicationUser -> {
                                // 生成 授权码
                                String authorizationCode = generateAuthorizationCode(clientId, username, redirectUri);
                                String url = application.getSpec().getRedirectUri() + "?code=" + authorizationCode + "&state=" + state;
                                return ServerResponse.status(HttpStatus.FOUND).location(URI.create(url)).build();
                            })
                            .switchIfEmpty(ServerResponse.ok().render(templateName,
                                Map.of("clientId", clientId,
                                    "redirectUri", redirectUri,
                                    "state", state,
                                    "app", vo,
                                    "username", username,
                                    ModelConst.TEMPLATE_ID, "oauth-authorize"
                                )
                            ));

                    });
            });
    }

    private HandlerFunction<ServerResponse> handlerApproveOrReject() {
        return request -> Mono.zip(templateNameResolver.resolveTemplateNameOrDefault(request.exchange(), "oauth-authorize"), getAuthentication())
            .flatMap(zip -> {
                String templateName = zip.getT1();
                Authentication authentication = zip.getT2();
                return request.bind(AuthorizeData.class)
                    .flatMap(authorizeData -> {
                        String username = authentication.getName();
                        String clientId = authorizeData.getClientId();
                        String state = authorizeData.getState();
                        String redirectUri1 = authorizeData.getRedirectUri();
                        Map<String, Object> model = new HashMap<>();

                        return applicationService.getByClientId(clientId)
                            .flatMap(application -> {
                                String redirectUri = application.getSpec().getRedirectUri();
                                model.put("redirectUri", redirectUri);
                                return authApplicationUserService.getByClientId(clientId, username)
                                    .flatMap(authApplicationUser -> {
                                        model.put("error", "authorized");
                                        model.put("errorMessage", "已授权请勿重复授权");
                                        return ServerResponse.ok().render(templateName, model);
                                    }).switchIfEmpty(Mono.defer(() -> {
                                        if (authorizeData.getApprove()) {
                                            return authApplicationUserService.create(clientId, username)
                                                .flatMap(authApplicationUser -> {
                                                    // 生成 授权码
                                                    String authorizationCode = generateAuthorizationCode(clientId, username, redirectUri);
                                                    // 构建重定向 URL，确保 state 参数安全
                                                    String successUrl = redirectUri + "?code=" + authorizationCode + "&state=" + (state != null ? state : "");
                                                    return ServerResponse.status(HttpStatus.FOUND).location(URI.create(successUrl)).build();
                                                })
                                                .doOnError(t -> {
                                                    model.put("error", "unknown");
                                                    model.put("errorMessage", t.getMessage());
                                                }).onErrorResume(e -> ServerResponse.ok().render(templateName, model));
                                        }else {
                                            // 用户拒绝授权，重定向回应用并携带错误信息
                                            String errorDescription = URLEncoder.encode("The user has denied your application access", StandardCharsets.UTF_8);
                                            String errorUrl = redirectUri + "?error=access_denied&error_description=" + errorDescription + "&state=" + state;
                                            return ServerResponse.status(HttpStatus.FOUND).location(URI.create(errorUrl)).build();
                                        }
                                    }));
                            })
                            .switchIfEmpty(Mono.defer(() -> {
                                model.put("error", "invalid_application");
                                model.put("errorMessage", "应用程序不存在");
                                model.put("redirectUri", redirectUri1);
                                return ServerResponse.ok().render(templateName, model);
                            }));
                    });
            });
    }

    private Mono<Authentication> getAuthentication() {
        return ReactiveSecurityContextHolder.getContext()
            .map(SecurityContext::getAuthentication);
    }

    /**
     * 生成授权码
     *
     * @param clientId    客户端 ID
     * @param username    用户名
     * @param redirectUri 回调地址
     * @return 授权码
     */
    private String generateAuthorizationCode(String clientId, String username, String redirectUri) {
        return authService.generateAuthorizationCode(username, clientId, redirectUri);
    }

}
