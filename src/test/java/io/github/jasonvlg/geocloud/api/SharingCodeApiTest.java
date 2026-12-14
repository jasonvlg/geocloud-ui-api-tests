package io.github.jasonvlg.geocloud.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;

import io.github.jasonvlg.geocloud.api.client.ApiClients;
import io.github.jasonvlg.geocloud.api.client.GraphQLClient;
import io.github.jasonvlg.geocloud.api.model.GroupedAsset;
import io.github.jasonvlg.geocloud.api.model.SharingCode;
import io.github.jasonvlg.geocloud.common.ExpectedData;
import io.github.jasonvlg.geocloud.common.TestConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

// No Allure steps: the AllureRestAssured filter already attaches each request and response to the report.
@Tag("api")
@DisplayName("API: sharing code of the shared asset")
class SharingCodeApiTest {

    private final TestConfig config = TestConfig.get();
    private GraphQLClient client;

    @BeforeEach
    void authenticate() {
        client = ApiClients.authenticated(config);
    }

    @Test
    @DisplayName("Sharing code is listed once with its known, still-valid expiry")
    void listsTheSharingCodeWithItsExpiry() {
        GroupedAsset asset = client.sharingCodes(config.groupedAssetId());

        assertThat(asset.id()).as("asset id").isEqualTo(config.groupedAssetId());
        assertThat(asset.sharingCodes())
                .as("sharing codes with id %s", config.sharingCode())
                .filteredOn(SharingCode::sharingCodeId, config.sharingCode())
                .singleElement()
                .satisfies(code -> {
                    assertThat(code.expireAt()).as("expireAt").isNotBlank();
                    // Comparing Instants tolerates Z vs +00:00. The exact value catches a reset expiry;
                    // the README notes that the tests fail once the code has expired.
                    Instant expireAt = Instant.parse(code.expireAt());
                    assertThat(expireAt).as("expireAt").isEqualTo(ExpectedData.sharingCodeExpiry());
                    assertThat(expireAt).as("expireAt").isAfter(Instant.now());
                });
    }
}
