package io.github.jasonvlg.geocloud.api.client;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

/** The GraphQL operations the tests send. Each document lives in {@code graphql/<operationName>.graphql}. */
public enum GraphQLOperation {

    SHARED_GROUPED_ASSET("sharedGroupedAsset", "sharedGroupedAsset"),
    GET_ANNOTATION_MEASUREMENTS("getAnnotationMeasurements", "asset"),
    GET_ASSET_SHARING_CODES("getAssetSharingCodes", "asset");

    private final String operationName;
    private final String rootField;
    // Loaded once, when the enum is initialised; the field is final, so it is safely shared.
    private final String document;

    GraphQLOperation(String operationName, String rootField) {
        this.operationName = operationName;
        this.rootField = rootField;
        this.document = load("graphql/" + operationName + ".graphql");
    }

    public String operationName() {
        return operationName;
    }

    /** The field under {@code data} that holds this operation's result. */
    public String rootField() {
        return rootField;
    }

    /** The GraphQL query text. */
    public String document() {
        return document;
    }

    private static String load(String path) {
        try (InputStream in = GraphQLOperation.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException(path + " not found on the test classpath");
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read " + path, e);
        }
    }
}
