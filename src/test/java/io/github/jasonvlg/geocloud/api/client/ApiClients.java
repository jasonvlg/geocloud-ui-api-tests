package io.github.jasonvlg.geocloud.api.client;

import io.github.jasonvlg.geocloud.common.TestConfig;

/** Builds ready-to-use clients. Each call returns a new client, so test classes never share one. */
public final class ApiClients {

    private ApiClients() {
    }

    /** Fetches a fresh signature and returns a client that sends it on every request. */
    public static GraphQLClient authenticated(TestConfig config) {
        String signature = new SignatureProvider(config).signature();
        return new GraphQLClient(ApiSpecs.authenticated(ApiSpecs.base(config), signature), ApiSpecs.JSON_MAPPER);
    }
}
