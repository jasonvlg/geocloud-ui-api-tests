package io.github.jasonvlg.geocloud.api.client;

import java.util.Map;

/** JSON body of every GraphQL POST. */
public record GraphQLRequest(String operationName, String query, Map<String, Object> variables) {
}
