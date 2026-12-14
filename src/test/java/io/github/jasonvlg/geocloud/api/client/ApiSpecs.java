package io.github.jasonvlg.geocloud.api.client;

import java.util.logging.Logger;

import io.github.jasonvlg.geocloud.common.TestConfig;
import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.builder.ResponseSpecBuilder;
import io.restassured.config.EncoderConfig;
import io.restassured.config.LogConfig;
import io.restassured.config.RestAssuredConfig;
import io.restassured.filter.Filter;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import io.restassured.specification.ResponseSpecification;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

/** Request and response specifications, built per client instead of through static REST Assured config. */
public final class ApiSpecs {

    private static final Logger LOG = Logger.getLogger(ApiSpecs.class.getName());
    private static final String AUTHORIZATION = "Authorization";

    /**
     * Shared JSON mapper; Jackson 3 mappers are immutable and thread-safe. Responses contain fields the records
     * don't model (e.g. {@code __typename}, {@code description}); a black-box client shouldn't break when the
     * schema adds fields.
     */
    public static final JsonMapper JSON_MAPPER = JsonMapper.builder()
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .build();

    /** Transport-level check only; GraphQL errors arrive with HTTP 200 and are checked by {@link GraphQLClient}. */
    public static final ResponseSpecification TRANSPORT_OK = new ResponseSpecBuilder()
            .expectStatusCode(200)
            .expectContentType(ContentType.JSON)
            .build();

    // Masks the signature header in REST Assured logs and in the Allure attachments.
    private static final LogConfig MASKED_LOG_CONFIG = LogConfig.logConfig().blacklistHeader(AUTHORIZATION);

    // Logs a non-200 response so a failed signature call is diagnosable. Safe: an error response contains no signature.
    private static final Filter LOG_NON_200_RESPONSE = (request, response, context) -> {
        Response result = context.next(request, response);
        if (result.statusCode() != 200) {
            LOG.warning(() -> "Signature request returned HTTP " + result.statusCode() + ": " + result.asString());
        }
        return result;
    };

    private ApiSpecs() {
    }

    /** Unauthenticated spec: GraphQL endpoint, JSON content type, Allure attachments, request and response logged if validation fails. */
    public static RequestSpecification base(TestConfig config) {
        return builder(config, MASKED_LOG_CONFIG.enableLoggingOfRequestAndResponseIfValidationFails())
                .addFilter(new AllureRestAssured())
                .build();
    }

    /** Spec for the signature request only. */
    public static RequestSpecification signatureSpec(TestConfig config) {
        // No Allure filter and no failure logging: the sharedGroupedAsset response body contains the signature,
        // and both would record it. Only a non-200 response, which has no signature, is logged.
        return builder(config, MASKED_LOG_CONFIG)
                .addFilter(LOG_NON_200_RESPONSE)
                .build();
    }

    private static RequestSpecBuilder builder(TestConfig config, LogConfig logConfig) {
        RestAssuredConfig restAssuredConfig = RestAssuredConfig.config()
                // Send "Content-Type: application/json" exactly, without "; charset=..." appended.
                .encoderConfig(EncoderConfig.encoderConfig().appendDefaultContentCharsetToContentTypeIfUndefined(false))
                .logConfig(logConfig);
        return new RequestSpecBuilder()
                .setBaseUri(config.graphqlUrl())
                .setContentType(ContentType.JSON)
                .setConfig(restAssuredConfig);
    }

    /** {@code base} plus {@code Authorization: Signature <signature>}. */
    public static RequestSpecification authenticated(RequestSpecification base, String signature) {
        return new RequestSpecBuilder()
                .addRequestSpecification(base)
                .addHeader(AUTHORIZATION, "Signature " + signature)
                .build();
    }
}
