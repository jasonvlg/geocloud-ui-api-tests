package io.github.jasonvlg.geocloud.api.client;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import io.github.jasonvlg.geocloud.common.TestConfig;
import tools.jackson.databind.JsonNode;

/**
 * Exchanges the configured sharing code for the signature that authorises later requests. The signature is kept
 * in memory only: never logged and never written to a report.
 */
public final class SignatureProvider {

    private static final String SHARED_GROUPED_ASSET_OUTPUT = "SharedGroupedAssetOutput";

    private final GraphQLClient unauthenticatedClient;
    private final String sharingCode;

    public SignatureProvider(TestConfig config) {
        this.unauthenticatedClient = new GraphQLClient(ApiSpecs.signatureSpec(config), ApiSpecs.JSON_MAPPER);
        this.sharingCode = config.sharingCode();
    }

    public String signature() {
        JsonNode result = unauthenticatedClient.execute(GraphQLOperation.SHARED_GROUPED_ASSET,
                Map.of("sharingCodeId", sharingCode), SHARED_GROUPED_ASSET_OUTPUT);
        String auth = GraphQLClient.stringField(result, "auth");
        // Only reports null or blank; a valid signature never reaches a failure message.
        assertThat(auth).as("sharedGroupedAsset.auth (signature) as a non-blank string").isNotBlank();
        return auth;
    }
}
