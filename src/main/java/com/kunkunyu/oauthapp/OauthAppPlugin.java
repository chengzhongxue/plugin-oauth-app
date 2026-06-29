package com.kunkunyu.oauthapp;

import com.kunkunyu.oauthapp.extension.Application;
import com.kunkunyu.oauthapp.extension.AuthApplicationUser;
import org.springframework.stereotype.Component;
import run.halo.app.extension.Scheme;
import run.halo.app.extension.SchemeManager;
import run.halo.app.extension.index.IndexSpecs;
import run.halo.app.plugin.BasePlugin;
import run.halo.app.plugin.PluginContext;
import java.util.Optional;

/**
 * <p>Plugin main class to manage the lifecycle of the plugin.</p>
 * <p>This class must be public and have a public constructor.</p>
 * <p>Only one main class extending {@link BasePlugin} is allowed per plugin.</p>
 *
 * @author chengzhongxue
 * @since 1.0.0
 */
@Component
public class OauthAppPlugin extends BasePlugin {

    private final SchemeManager schemeManager;

    public OauthAppPlugin(PluginContext pluginContext, SchemeManager schemeManager) {
        super(pluginContext);
        this.schemeManager = schemeManager;
    }

    @Override
    public void start() {
        schemeManager.register(Application.class, indexSpecs -> {
            indexSpecs.add(IndexSpecs.<Application, String>single("spec.owner", String.class)
                .indexFunc(
                    application -> Optional.ofNullable(application.getSpec())
                        .map(Application.ApplicationSpec::getOwner)
                        .orElse(null)
                )
            );
            indexSpecs.add(IndexSpecs.<Application, String>single("spec.clientId", String.class)
                .indexFunc(
                    application -> Optional.ofNullable(application.getSpec())
                        .map(Application.ApplicationSpec::getClientId)
                        .orElse(null)
                )
            );
            indexSpecs.add(IndexSpecs.<Application, String>single("spec.displayName", String.class)
                .indexFunc(
                    application -> Optional.ofNullable(application.getSpec())
                        .map(Application.ApplicationSpec::getDisplayName)
                        .orElse(null)
                )
            );
            indexSpecs.add(IndexSpecs.<Application, String>single("spec.website", String.class)
                .indexFunc(
                    application -> Optional.ofNullable(application.getSpec())
                        .map(Application.ApplicationSpec::getWebsite)
                        .orElse(null)
                )
            );
        });
        schemeManager.register(AuthApplicationUser.class, indexSpecs -> {
            indexSpecs.add(IndexSpecs.<AuthApplicationUser, String>single("user", String.class)
                .indexFunc(
                    authApplicationUser -> Optional.ofNullable(authApplicationUser.getUser())
                        .orElse(null)
                )
            );
            indexSpecs.add(IndexSpecs.<AuthApplicationUser, String>single("clientId", String.class)
                .indexFunc(
                    authApplicationUser -> Optional.ofNullable(authApplicationUser.getClientId())
                        .orElse(null)
                )
            );
        });
    }

    @Override
    public void stop() {
        schemeManager.unregister(Scheme.buildFromType(Application.class));
        schemeManager.unregister(Scheme.buildFromType(AuthApplicationUser.class));
    }
}
