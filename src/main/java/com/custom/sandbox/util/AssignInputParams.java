package com.custom.sandbox.util;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.*;

public class AssignInputParams {

    private final ObjectMapper mapper = new ObjectMapper();

    public Map<String, String> resolveInputs(
            JsonNode ruleEndpoint,
            Map<String, String> pathParams,
            Map<String, String> queryParams,
            Map<String, String> headers,
            JsonNode body
    ) {
        Map<String, String> resolvedInputs = new HashMap<>();

        JsonNode inputNode = ruleEndpoint.path("input");
        if (inputNode.isMissingNode()) return resolvedInputs;

        inputNode.fieldNames().forEachRemaining(inputKey -> {
            JsonNode inputDef = inputNode.get(inputKey);
            List<String> from = mapper.convertValue(inputDef.get("from"), List.class);
            List<String> paths = mapper.convertValue(inputDef.get("paths"), List.class);

            for (String source : from) {
                for (String path : paths) {
                    String value = null;

                    switch (source) {
                        case "path" -> value = pathParams.get(path);
                        case "query" -> value = queryParams.get(path);
                        case "header" -> value = headers.get(path.toLowerCase());
                        case "body" -> value = getValueFromJson(body, path);
                    }

                    if (value != null) {
                        resolvedInputs.put(inputKey, value);
                        break; // stop at first match
                    }
                }
                if (resolvedInputs.containsKey(inputKey)) break;
            }
        });

        return resolvedInputs;
    }

    private String getValueFromJson(JsonNode node, String dotPath) {
        if (node == null || dotPath == null) return null;
        String[] parts = dotPath.split("\\.");
        for (String part : parts) {
            if (node == null) return null;
            node = node.path(part);
        }
        return node.isMissingNode() ? null : node.asText();
    }
}
