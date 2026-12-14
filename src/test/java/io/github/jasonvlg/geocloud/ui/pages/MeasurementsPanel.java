package io.github.jasonvlg.geocloud.ui.pages;

import java.util.regex.Pattern;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

/** The Measurements panel of the viewer. Exposes locators only; the tests assert on them. */
public final class MeasurementsPanel {

    private static final Pattern STARTS_WITH_DIGIT = Pattern.compile("^\\d");

    private final Page page;

    MeasurementsPanel(Page page) {
        this.page = page;
    }

    /** One list item per measurement. */
    public Locator rows() {
        return root().getByRole(AriaRole.LIST).getByRole(AriaRole.LISTITEM);
    }

    /** The card (row) of the measurement with the given name. */
    public Locator card(String name) {
        // The card's title attribute holds the measurement name.
        return rows().filter(new Locator.FilterOptions()
                .setHas(page.getByTitle(name, new Page.GetByTitleOptions().setExact(true))));
    }

    /** The displayed distance of the measurement with the given name. */
    public Locator distanceOf(String name) {
        // The distance is the only text in the card that starts with a digit. Deliberately not a tighter pattern
        // (e.g. including the unit): that would turn a wrong unit into "not found" and lose the useful text diff
        // (Expected 28.5756' / Received 8.7098 m).
        return card(name).getByText(STARTS_WITH_DIGIT);
    }

    /** The panel itself. */
    public Locator root() {
        // CSS because the panel has no test id or landmark role. MuiDrawer-paper is MUI's stable component
        // class (not a generated css-* class), narrowed to the drawer that holds the panel's own button.
        return page.locator(".MuiDrawer-paper").filter(new Locator.FilterOptions().setHas(
                page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Take measurement").setExact(true))));
    }
}
