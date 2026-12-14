package io.github.jasonvlg.geocloud.common;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Properties;

/**
 * Immutable test configuration, loaded once.
 * <p>
 * Lookup order per key: system property, then environment variable in upper snake case
 * ({@code ui.headless} becomes {@code UI_HEADLESS}), then {@code config.properties}.
 */
public record TestConfig(
        String graphqlUrl,
        String sharedAssetBaseUrl,
        String groupedAssetId,
        String sharingCode,
        boolean headless,
        long navigationTimeoutMs,
        long actionTimeoutMs,
        long assertionTimeoutMs) {

    private static final String CONFIG_FILE = "config.properties";
    private static final TestConfig INSTANCE = load();

    public static TestConfig get() {
        return INSTANCE;
    }

    /** The shared-asset URL for the configured asset, opened in the given unit system. */
    public String sharedAssetUrl(Units unit) {
        return "%s/%s?code=%s&measurementUnit=%s&previewTypes=POINT_CLOUD"
                .formatted(sharedAssetBaseUrl, groupedAssetId, sharingCode, unit.name());
    }

    private static TestConfig load() {
        Properties file = readConfigFile();
        return new TestConfig(
                required(file, "api.graphql.url"),
                stripTrailingSlash(required(file, "ui.shared.asset.base.url")),
                required(file, "asset.grouped.id"),
                required(file, "asset.sharing.code"),
                // -Dheadless=false is a short alias for -Dui.headless=false
                parseBoolean("ui.headless", required(file, "ui.headless", "headless")),
                parseLong("ui.timeout.navigation.ms", required(file, "ui.timeout.navigation.ms")),
                parseLong("ui.timeout.action.ms", required(file, "ui.timeout.action.ms")),
                parseLong("ui.timeout.assertion.ms", required(file, "ui.timeout.assertion.ms")));
    }

    private static String required(Properties file, String key, String... systemPropertyAliases) {
        String value = lookup(file, key, systemPropertyAliases);
        if (value.isEmpty()) {
            throw new IllegalStateException("Missing required config '%s': set -D%s, env %s or add it to %s"
                    .formatted(key, key, envName(key), CONFIG_FILE));
        }
        return value;
    }

    /** Returns the stripped value, or an empty string if the key is not set anywhere. */
    private static String lookup(Properties file, String key, String... systemPropertyAliases) {
        String value = System.getProperty(key);
        for (String alias : systemPropertyAliases) {
            if (value == null) {
                value = System.getProperty(alias);
            }
        }
        if (value == null) {
            value = System.getenv(envName(key));
        }
        if (value == null) {
            value = file.getProperty(key);
        }
        return value == null ? "" : value.strip();
    }

    private static String envName(String key) {
        return key.replace('.', '_').toUpperCase(Locale.ROOT);
    }

    private static boolean parseBoolean(String key, String value) {
        return switch (value.toLowerCase(Locale.ROOT)) {
            case "true" -> true;
            case "false" -> false;
            default -> throw new IllegalStateException(
                    "Config '%s' must be true or false but was '%s'".formatted(key, value));
        };
    }

    private static long parseLong(String key, String value) {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            throw new IllegalStateException(
                    "Config '%s' must be a whole number but was '%s'".formatted(key, value), e);
        }
    }

    private static String stripTrailingSlash(String url) {
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    private static Properties readConfigFile() {
        try (InputStream in = TestConfig.class.getClassLoader().getResourceAsStream(CONFIG_FILE)) {
            if (in == null) {
                throw new IllegalStateException(CONFIG_FILE + " not found on the test classpath");
            }
            Properties properties = new Properties();
            properties.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            return properties;
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read " + CONFIG_FILE, e);
        }
    }
}
