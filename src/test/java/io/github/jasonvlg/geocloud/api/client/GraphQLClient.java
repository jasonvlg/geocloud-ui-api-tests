package io.github.jasonvlg.geocloud.api.client;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.fail;

import java.util.Map;

import io.github.jasonvlg.geocloud.api.model.GroupedAsset;
import io.restassured.specification.RequestSpecification;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Sends GraphQL operations and checks the result type.
 * <p>
 * The request body and the response are (de)serialised with the given Jackson mapper, never with
 * REST Assured's own object-mapper detection.
 */
public final class GraphQLClient {

    private static final String GROUPED_ASSET_OUTPUT = "GroupedAssetOutput";

    private final RequestSpecification spec;
    private final JsonMapper mapper;

    public GraphQLClient(RequestSpecification spec, JsonMapper mapper) {
        this.spec = spec;
        this.mapper = mapper;
    }

    public GroupedAsset measurements(String groupedAssetId) {
        return execute(GraphQLOperation.GET_ANNOTATION_MEASUREMENTS, Map.of("groupedAssetId", groupedAssetId),
                GROUPED_ASSET_OUTPUT, GroupedAsset.class);
    }

    public GroupedAsset sharingCodes(String groupedAssetId) {
        return execute(GraphQLOperation.GET_ASSET_SHARING_CODES, Map.of("groupedAssetId", groupedAssetId),
                GROUPED_ASSET_OUTPUT, GroupedAsset.class);
    }

    public <T> T execute(GraphQLOperation operation, Map<String, Object> variables, String expectedTypename,
                         Class<T> type) {
        return mapper.treeToValue(execute(operation, variables, expectedTypename), type);
    }

    /**
     * Posts the operation and returns {@code data.<rootField>}, after checking that the call
     * succeeded at the HTTP level, returned no GraphQL errors and has the expected {@code __typename}.
     */
    public JsonNode execute(GraphQLOperation operation, Map<String, Object> variables, String expectedTypename) {
        String requestBody = mapper.writeValueAsString(
                new GraphQLRequest(operation.operationName(), operation.document(), variables));

        String responseBody = given(spec)
                .body(requestBody)
                .when()
                .post()
                .then()
                .spec(ApiSpecs.TRANSPORT_OK)
                .extract()
                .asString();

        JsonNode response = mapper.readTree(responseBody);

        JsonNode errors = response.path("errors");
        if (errors.isArray() && !errors.isEmpty()) {
            fail("%s returned GraphQL errors: %s", operation.operationName(), errors);
        }

        JsonNode result = response.path("data").path(operation.rootField());
        String typename = stringField(result, "__typename");
        if (!expectedTypename.equals(typename)) {
            String message = stringField(result, "message");
            fail("%s returned __typename '%s' instead of '%s': %s", operation.operationName(), typename,
                    expectedTypename, message == null ? "<no message>" : message);
        }
        return result;
    }

    /**
     * The field's value if it is a JSON string, otherwise null (missing, null, object, ...).
     * Avoids {@code asString()}, which throws Jackson's own exception on an object or array.
     */
    static String stringField(JsonNode node, String fieldName) {
        JsonNode field = node.path(fieldName);
        return field.isString() ? field.stringValue() : null;
    }
}
