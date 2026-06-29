package com.kunkunyu.oauthapp.service.impl;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.kunkunyu.oauthapp.service.AuthService;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Component;
import org.springframework.util.AlternativeJdkIdGenerator;
import org.springframework.util.IdGenerator;
import org.springframework.web.filter.reactive.ServerWebExchangeContextFilter;
import org.springframework.web.server.ServerWebInputException;
import reactor.core.publisher.Mono;
import run.halo.app.extension.Metadata;
import run.halo.app.extension.ReactiveExtensionClient;
import run.halo.app.infra.ExternalUrlSupplier;
import run.halo.app.security.PersonalAccessToken;
import run.halo.app.security.authentication.CryptoService;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * 认证服务实现
 */
@Slf4j
@Component
public class AuthServiceImpl implements AuthService {

    private final ReactiveExtensionClient client;

    private final IdGenerator idGenerator;

    private final JwtEncoder jwtEncoder;

    private final ExternalUrlSupplier externalUrl;

    private Clock clock;

    private final String keyId;


    private final Cache<String, AuthCodeInfo> authorizationCodes = CacheBuilder.newBuilder()
        .expireAfterWrite(60, TimeUnit.SECONDS)
        .maximumSize(1000)
        .build();

    public AuthServiceImpl(ReactiveExtensionClient client, CryptoService cryptoService,
        ExternalUrlSupplier externalUrl) {
        this.client = client;
        this.idGenerator = new AlternativeJdkIdGenerator();
        var jwk = cryptoService.getJwk();
        this.jwtEncoder = new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(jwk)));
        this.keyId = jwk.getKeyID();
        this.externalUrl = externalUrl;
        this.clock = Clock.systemUTC();
    }

    public Mono<String> createPersonalAccessToken(String username) {

        var personalAccessToken = new PersonalAccessToken();
        Metadata metadata = new Metadata();
        metadata.setGenerateName("pat-");
        personalAccessToken.setMetadata(metadata);
        personalAccessToken.getSpec().setUsername(username);
        personalAccessToken.getSpec().setName("OAutUserInfo");
        personalAccessToken.getSpec().setDescription("获取用户信息");
        List<String> roles = new ArrayList<>();
        roles.add("role-template-view-oauth-app-user");
        personalAccessToken.getSpec().setRoles(roles);

        // 设置当前时间后 10 秒过期
        var expiresAt = java.time.Instant.now().plusSeconds(3);
        personalAccessToken.getSpec().setExpiresAt(expiresAt);
        personalAccessToken.getSpec().setTokenId(idGenerator.generateId().toString());
        return client.create(personalAccessToken)
            .flatMap(pat -> generateToken(pat));
    }

    public Mono<String> generateToken(PersonalAccessToken pat) {
        return Mono.deferContextual(
                contextView -> {
                    var externalUrl = ServerWebExchangeContextFilter.getExchange(contextView)
                        .map(exchange -> this.externalUrl.getURL(exchange.getRequest()))
                        .orElse(null);
                    if (externalUrl == null) {
                        return Mono.error(new ServerWebInputException("Server web exchange is "
                            + "required"));
                    }
                    var claimsBuilder = JwtClaimsSet.builder()
                        .issuer(externalUrl.toString())
                        .id(pat.getSpec().getTokenId())
                        .subject(pat.getSpec().getUsername())
                        .issuedAt(clock.instant())
                        .claim("pat_name", pat.getMetadata().getName());
                    var expiresAt = pat.getSpec().getExpiresAt();
                    if (expiresAt != null) {
                        claimsBuilder.expiresAt(expiresAt);
                    }
                    var headerBuilder = JwsHeader.with(SignatureAlgorithm.RS256)
                        .keyId(this.keyId);
                    var jwt = jwtEncoder.encode(JwtEncoderParameters.from(
                        headerBuilder.build(),
                        claimsBuilder.build()));
                    return Mono.just(jwt);
                }
            )
            .map(jwt -> PersonalAccessToken.PAT_TOKEN_PREFIX + jwt.getTokenValue());
    }


    public AuthCodeInfo getAuthCodeInfo(String code) {
        return authorizationCodes.getIfPresent(code);
    }

    public void removeAuthCodeInfo(String code) {
        authorizationCodes.invalidate(code);
    }

    /**
     * 生成授权码
     */
    public String generateAuthorizationCode(String username, String applicationName, String redirectUri) {
        String code = UUID.randomUUID().toString().replace("-", "");
        AuthCodeInfo codeInfo = new AuthCodeInfo(username, applicationName, redirectUri);
        authorizationCodes.put(code, codeInfo);
        return code;
    }

    /**
     * 授权码信息
     */
    public static class AuthCodeInfo {
        private final String username;
        private final String applicationName;
        private final String redirectUri;

        public AuthCodeInfo(String username, String applicationName, String redirectUri) {
            this.username = username;
            this.applicationName = applicationName;
            this.redirectUri = redirectUri;
        }

        public String getUsername() {
            return username;
        }

        public String getApplicationName() {
            return applicationName;
        }

        public String getRedirectUri() {
            return redirectUri;
        }

    }
}
