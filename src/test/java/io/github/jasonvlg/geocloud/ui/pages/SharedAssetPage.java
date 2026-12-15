package io.github.jasonvlg.geocloud.ui.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.WaitUntilState;
import io.github.jasonvlg.geocloud.common.TestConfig;
import io.github.jasonvlg.geocloud.common.Units;

/** The public shared-asset viewer. Exposes actions and locators only; the tests assert on them. */
public final class SharedAssetPage {

    private final Page page;
    private final TestConfig config;

    public SharedAssetPage(Page page, TestConfig config) {
        this.page = page;
        this.config = config;
    }

    /** Opens the shared asset in the given unit system. */
    public SharedAssetPage open(Units unit) {
        // The tests wait web-first for the measurement button anyway; waiting for the full load event on a heavy
        // WebGL page only adds timeout risk.
        page.navigate(config.sharedAssetUrl(unit), new Page.NavigateOptions().setWaitUntil(WaitUntilState.DOMCONTENTLOADED));
        return this;
    }

    /**
     * The button that opens the Measurements panel. Its being visible signals that the viewer is ready; the point
     * cloud itself may still be loading, and the Measurements panel works without it.
     */
    public Locator measurementToolButton() {
        return page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Open measurement tool").setExact(true));
    }

    public MeasurementsPanel openMeasurementsPanel() {
        measurementToolButton().click();
        return new MeasurementsPanel(page);
    }
}
