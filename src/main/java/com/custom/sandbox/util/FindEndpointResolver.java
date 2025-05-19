package com.custom.sandbox.util;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class FindEndpointResolver {

    public static class EndpointResult {
        public JsonNode endpoint;
        public Map<String, String> pathParams;

        public EndpointResult(JsonNode endpoint, Map<String, String> pathParams) {
            this.endpoint = endpoint;
            this.pathParams = pathParams;
        }
    }

    public EndpointResult resolve(JsonNode ruleJson, String method, String actualPath) {
        JsonNode endpoints = ruleJson.path("endpoints");

        if (endpoints.isMissingNode()) return null;

        for (Iterator<String> it = endpoints.fieldNames(); it.hasNext(); ) {
            String ruleKey = it.next(); // example: GET-/api/v1/customers/{routingNumber}/{accountNumber}/profile

            if (!ruleKey.startsWith(method + "-")) continue;

            String rulePath = ruleKey.substring((method + "-").length());

            // Convert rulePath into regex pattern
            String regex = rulePath.replaceAll("\\{([^/]+)}", "([^/]+)");
            Pattern pattern = Pattern.compile("^" + regex + "$");
            Matcher matcher = pattern.matcher(actualPath);

            if (matcher.matches()) {
                // extract path param names from rulePath
                List<String> paramNames = extractPathParams(rulePath);
                Map<String, String> pathParams = new HashMap<>();

                for (int i = 0; i < paramNames.size(); i++) {
                    pathParams.put(paramNames.get(i), matcher.group(i + 1));
                }

                return new EndpointResult(endpoints.get(ruleKey), pathParams);
            }
        }

        return null; // no match found
    }

    private List<String> extractPathParams(String path) {
        List<String> params = new ArrayList<>();
        Matcher m = Pattern.compile("\\{([^/]+)}").matcher(path);
        while (m.find()) {
            params.add(m.group(1));
        }
        return params;
    }
}
