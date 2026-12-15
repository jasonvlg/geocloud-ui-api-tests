package io.github.jasonvlg.geocloud.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import io.github.jasonvlg.geocloud.api.client.ApiClients;
import io.github.jasonvlg.geocloud.api.client.GraphQLClient;
import io.github.jasonvlg.geocloud.api.model.GroupedAsset;
import io.github.jasonvlg.geocloud.api.model.MeasurementAnnotation;
import io.github.jasonvlg.geocloud.common.ExpectedData;
import io.github.jasonvlg.geocloud.common.ExpectedData.ExpectedMeasurement;
import io.github.jasonvlg.geocloud.common.TestConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

// No Allure steps: the AllureRestAssured filter already attaches each request and response to the report.
@Tag("api")
@DisplayName("API: measurements of the shared asset")
class MeasurementsApiTest {

    private final TestConfig config = TestConfig.get();
    private GraphQLClient client;

    @BeforeEach
    void authenticate() {
        client = ApiClients.authenticated(config);
    }

    @Test
    @DisplayName("Two measurements with their names, type and X, Y, Z points")
    void returnsBothMeasurementsWithTheirPoints() {
        List<ExpectedMeasurement> expected = ExpectedData.measurements();

        GroupedAsset asset = client.measurements(config.groupedAssetId());

        assertThat(asset.id()).as("asset id").isEqualTo(config.groupedAssetId());
        assertThat(asset.measurementAnnotations())
                .as("measurement annotations")
                .hasSize(2)
                .extracting(MeasurementAnnotation::title)
                .containsExactlyInAnyOrderElementsOf(expected.stream().map(ExpectedMeasurement::name).toList());

        // Annotation order does not matter, so match each one by title; point order within it does.
        for (ExpectedMeasurement measurement : expected) {
            MeasurementAnnotation actual = annotationTitled(asset, measurement.name());
            assertThat(actual.data()).as("data of '%s'", measurement.name()).isNotNull();
            assertThat(actual.data().measurementType())
                    .as("measurementType of '%s'", measurement.name())
                    .isEqualTo(measurement.measurementType());
            // Exact values: points are stored data, so any change, however small, means the stored measurement
            // changed. JSON doubles round-trip exactly.
            assertThat(actual.data().points())
                    .as("points of '%s'", measurement.name())
                    .containsExactlyElementsOf(measurement.points());
        }
    }

    private static MeasurementAnnotation annotationTitled(GroupedAsset asset, String title) {
        return asset.measurementAnnotations().stream()
                .filter(annotation -> title.equals(annotation.title()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("No measurement annotation titled '" + title + "'"));
    }
}
