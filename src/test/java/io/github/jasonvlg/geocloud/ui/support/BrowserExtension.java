package io.github.jasonvlg.geocloud.ui.support;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Logger;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.Tracing;
import com.microsoft.playwright.assertions.PlaywrightAssertions;
import io.github.jasonvlg.geocloud.common.TestConfig;
import io.qameta.allure.Allure;
import io.qameta.allure.AttachmentOptions;
import org.junit.jupiter.api.extension.AfterAllCallback;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolver;

/**
 * Playwright lifecycle: one {@link Playwright} and one {@link Browser} per test class, one fresh
 * {@link BrowserContext} per test. Injects {@link Page} into test methods.
 * <p>
 * A new context has empty local storage, which is what gives every test a clean state. Playwright objects are
 * not thread-safe, so the test methods of a class must run on the same thread; JUnit does that by default, since
 * this project doesn't enable parallel execution.
 * <p>
 * On failure, a full-page screenshot and a trace are saved under
 * {@code target/playwright-artifacts/<class>/<method>/}; only the screenshot is attached to Allure.
 */
public final class BrowserExtension
        implements BeforeAllCallback, AfterAllCallback, BeforeEachCallback, AfterEachCallback, ParameterResolver {

    private static final Logger LOG = Logger.getLogger(BrowserExtension.class.getName());
    private static final ExtensionContext.Namespace NAMESPACE = ExtensionContext.Namespace.create(BrowserExtension.class);
    private static final Path ARTIFACTS_ROOT = Path.of("target", "playwright-artifacts");

    private static final String PLAYWRIGHT = "playwright";
    private static final String BROWSER = "browser";
    private static final String CONTEXT = "context";
    private static final String PAGE = "page";

    @Override
    public void beforeAll(ExtensionContext context) {
        TestConfig config = TestConfig.get();
        ExtensionContext.Store store = context.getStore(NAMESPACE);

        Playwright playwright = Playwright.create();
        store.put(PLAYWRIGHT, playwright);

        store.put(BROWSER, playwright.chromium().launch(new BrowserType.LaunchOptions().setHeadless(config.headless())));

        // Playwright's own global setting; every class sets the same configured value.
        PlaywrightAssertions.setDefaultAssertionTimeout(config.assertionTimeoutMs());
    }

    @Override
    public void beforeEach(ExtensionContext context) {
        TestConfig config = TestConfig.get();
        ExtensionContext.Store store = context.getStore(NAMESPACE);
        Browser browser = store.get(BROWSER, Browser.class);

        // Never a persistent context or storageState: the fresh context guarantees clean local storage.
        BrowserContext browserContext = browser.newContext(new Browser.NewContextOptions()
                .setViewportSize(1920, 1080)
                // Fixes the number format (decimal point) in the UI.
                .setLocale("en-US"));
        // Stored straight away, so afterEach closes it even if a later step here fails.
        store.put(CONTEXT, browserContext);
        browserContext.setDefaultTimeout(config.actionTimeoutMs());
        browserContext.setDefaultNavigationTimeout(config.navigationTimeoutMs());
        browserContext.tracing().start(new Tracing.StartOptions().setScreenshots(true).setSnapshots(true));
        store.put(PAGE, browserContext.newPage());
    }

    @Override
    public void afterEach(ExtensionContext context) {
        ExtensionContext.Store store = context.getStore(NAMESPACE);
        // Removed from the store so we close the context here, exactly once.
        Page page = store.remove(PAGE, Page.class);
        BrowserContext browserContext = store.remove(CONTEXT, BrowserContext.class);
        if (browserContext == null) {
            return; // beforeEach failed before creating it: nothing to save or close
        }
        try (browserContext) {
            if (context.getExecutionException().isPresent() && page != null) {
                saveFailureArtifacts(context, page, browserContext);
            } else {
                // Passed, or beforeEach failed before the page existed: there is nothing useful to save.
                stopTracing(browserContext, new Tracing.StopOptions());
            }
        }
    }

    @Override
    public void afterAll(ExtensionContext context) {
        ExtensionContext.Store store = context.getStore(NAMESPACE);
        Browser browser = store.remove(BROWSER, Browser.class);
        Playwright playwright = store.remove(PLAYWRIGHT, Playwright.class);
        try {
            if (browser != null) {
                browser.close();
            }
        } finally {
            if (playwright != null) {
                playwright.close();
            }
        }
    }

    @Override
    public boolean supportsParameter(ParameterContext parameterContext, ExtensionContext extensionContext) {
        return parameterContext.getDeclaringExecutable() instanceof Method
                && parameterContext.getParameter().getType() == Page.class;
    }

    @Override
    public Object resolveParameter(ParameterContext parameterContext, ExtensionContext extensionContext) {
        return extensionContext.getStore(NAMESPACE).get(PAGE, Page.class);
    }

    private static void saveFailureArtifacts(ExtensionContext context, Page page, BrowserContext browserContext) {
        Path dir = ARTIFACTS_ROOT
                .resolve(context.getRequiredTestClass().getSimpleName())
                .resolve(context.getRequiredTestMethod().getName());
        Path screenshot = dir.resolve("failure.png");
        Path trace = dir.resolve("trace.zip");
        try {
            Files.createDirectories(dir);
            page.screenshot(new Page.ScreenshotOptions().setPath(screenshot).setFullPage(true));
        } catch (IOException e) {
            throw new UncheckedIOException("Could not create " + dir, e);
        } finally {
            // Saved even if the screenshot fails: the trace is the more useful artifact.
            stopTracing(browserContext, new Tracing.StopOptions().setPath(trace));
        }
        // The trace stays on disk only: it records the app's network traffic, including the signature request,
        // which we keep out of Allure.
        attach("failure.png", "image/png", screenshot, "png");
        LOG.warning(() -> "Playwright failure artifacts saved to " + dir.toAbsolutePath()
                + " (open the trace with: ./mvnw exec:java -e -Dexec.mainClass=com.microsoft.playwright.CLI"
                + " -Dexec.args=\"show-trace " + trace + "\")");
    }

    /** Stops tracing; a failure here is logged, not thrown, so it can't hide the test's own error. */
    private static void stopTracing(BrowserContext browserContext, Tracing.StopOptions options) {
        try {
            browserContext.tracing().stop(options);
        } catch (RuntimeException e) {
            LOG.warning(() -> "Could not stop Playwright tracing: " + e);
        }
    }

    private static void attach(String name, String type, Path file, String extension) {
        try (InputStream in = Files.newInputStream(file)) {
            Allure.attachment(name, type, in, AttachmentOptions.withFileExtension(extension));
        } catch (IOException e) {
            throw new UncheckedIOException("Could not attach " + file, e);
        }
    }
}
