package io.github.jasonvlg.geocloud.ui;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.qameta.allure.Allure.step;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.assertions.LocatorAssertions;
import io.github.jasonvlg.geocloud.common.ExpectedData;
import io.github.jasonvlg.geocloud.common.ExpectedData.ExpectedMeasurement;
import io.github.jasonvlg.geocloud.common.TestConfig;
import io.github.jasonvlg.geocloud.common.Units;
import io.github.jasonvlg.geocloud.ui.pages.MeasurementsPanel;
import io.github.jasonvlg.geocloud.ui.pages.SharedAssetPage;
import io.github.jasonvlg.geocloud.ui.support.BrowserExtension;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * Each test compares against {@link ExpectedData} on its own, never against the other test's result.
 * <p>
 * The expected text is the exact distance derived from the API points, rounded to the UI's precision.
 * Java's HALF_UP rounding can differ from the UI only on an exact tie in the next decimal; these values are far from one.
 * <p>
 * Steps use Allure's lambda API, so they show in the report without AspectJ or {@code @Step} annotations. Step names
 * are fixed; on failure, Playwright's assertion message names the locator (and so the measurement) and the values.
 */
@Tag("ui")
@DisplayName("UI: Measurements panel of the shared asset")
@ExtendWith(BrowserExtension.class)
class MeasurementsUiTest {

    private final TestConfig config = TestConfig.get();

    @Test
    @DisplayName("Metric: two measurements with their distances in metres")
    void metricUnits(Page page) {
        SharedAssetPage sharedAsset = step("User opens the shared asset in metric units",
                () -> new SharedAssetPage(page, config).open(Units.METRIC));

        // The viewer is slow to load, so this one check uses the navigation timeout.
        step("User sees the viewer has loaded",
                () -> assertThat(sharedAsset.measurementToolButton()).isVisible(
                        new LocatorAssertions.IsVisibleOptions().setTimeout(config.navigationTimeoutMs())));

        MeasurementsPanel panel = step("User opens the Measurements panel", sharedAsset::openMeasurementsPanel);

        step("User sees the Measurements panel",
                () -> assertThat(panel.root()).isVisible());

        step("User sees two measurements in the list",
                () -> assertThat(panel.rows()).hasCount(2));

        step("User sees each measurement by its name", () -> {
            for (ExpectedMeasurement measurement : ExpectedData.measurements()) {
                assertThat(panel.card(measurement.name())).isVisible();
                assertThat(panel.card(measurement.name())).containsText(measurement.name());
            }
        });

        step("User sees each distance in metres", () -> {
            for (ExpectedMeasurement measurement : ExpectedData.measurements()) {
                assertThat(panel.distanceOf(measurement.name()))
                        .hasText(Units.METRIC.displayed(measurement.distanceMetres()));
            }
        });
    }

    @Test
    @DisplayName("Imperial: distances shown in international feet")
    void imperialUnits(Page page) {
        SharedAssetPage sharedAsset = step("User opens the shared asset in imperial units",
                () -> new SharedAssetPage(page, config).open(Units.IMPERIAL_INTERNATIONAL_FEET));

        // The viewer is slow to load, so this one check uses the navigation timeout.
        step("User sees the viewer has loaded",
                () -> assertThat(sharedAsset.measurementToolButton()).isVisible(
                        new LocatorAssertions.IsVisibleOptions().setTimeout(config.navigationTimeoutMs())));

        MeasurementsPanel panel = step("User opens the Measurements panel", sharedAsset::openMeasurementsPanel);

        step("User sees the Measurements panel",
                () -> assertThat(panel.root()).isVisible());

        step("User sees two measurements in the list",
                () -> assertThat(panel.rows()).hasCount(2));

        step("User sees each measurement by its name", () -> {
            for (ExpectedMeasurement measurement : ExpectedData.measurements()) {
                assertThat(panel.card(measurement.name())).isVisible();
                assertThat(panel.card(measurement.name())).containsText(measurement.name());
            }
        });

        // The exact text, e.g. 28.5756', also proves the unit is feet and not metres.
        step("User sees each distance in international feet", () -> {
            for (ExpectedMeasurement measurement : ExpectedData.measurements()) {
                assertThat(panel.distanceOf(measurement.name()))
                        .hasText(Units.IMPERIAL_INTERNATIONAL_FEET.displayed(measurement.distanceMetres()));
            }
        });
    }
}
