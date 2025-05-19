package com.custom.sandbox.service;

import com.custom.sandbox.util.FindEndpointResolver;
import com.custom.sandbox.util.FindEndpointResolver.EndpointResult;
import com.custom.sandbox.util.AssignInputParams;
import com.custom.sandbox.util.StaticRuleProcessorFromInputMap;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.io.File;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;

@Service
public class PostRequestHandlerService implements RequestHandlerService {

    private static final String RULES_BASE_PATH = "/Users/veeramadamanchi/Downloads/custom-sandbox/src/main/resources/rules";
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final FindEndpointResolver endpointResolver = new FindEndpointResolver();
    private final AssignInputParams inputResolver = new AssignInputParams();

    @Override
    public String process(String body, Map<String, String> headers, Map<String, String> queryParams, List<String> pathSegments, JsonNode jsnData) {
        String apiName = headers.getOrDefault("api_name", "NOT_PROVIDED");

        try {
            JsonNode ruleJson = loadRuleJson(apiName);
            if (ruleJson == null) return error("Rule file not found for api_name: " + apiName);

            String path = reconstructPath(pathSegments);
            EndpointResult result = endpointResolver.resolve(ruleJson, "POST", path);
            if (result == null) return error("No matching endpoint in rule for path: " + path);

            JsonNode endpointRule = result.endpoint;
            JsonNode bodyJson = parseBodyAsJson(body);

            Map<String, String> inputs = inputResolver.resolveInputs(endpointRule, result.pathParams, queryParams, headers, bodyJson);
            JsonNode response = null;
            if (headers.get("static").equals("Y")) {
                response = StaticRuleProcessorFromInputMap.process(endpointRule, inputs,jsnData);
            }else{

            }
            assert response != null;
            if (response.isEmpty()) return error("No matching rule scenario for resolved inputs.");

            return response.toPrettyString();

        } catch (Exception e) {
            return error("Failed to process rule for api_name: " + apiName + "\nError: " + e.getMessage());
        }
    }

    private JsonNode parseBodyAsJson(String body) {
        try {
            return (body != null && !body.isBlank()) ? objectMapper.readTree(body) : objectMapper.createObjectNode();
        } catch (Exception e) {
            return objectMapper.createObjectNode();
        }
    }

    private JsonNode loadRuleJson(String apiName) throws Exception {
        File ruleFile = Paths.get(RULES_BASE_PATH, apiName + ".json").toFile();
        return ruleFile.exists() ? objectMapper.readTree(ruleFile) : null;
    }

    private String reconstructPath(List<String> pathSegments) {
        return "/" + String.join("/", pathSegments);
    }

    private String error(String message) {
        return "{ \"error\": \"" + message + "\" }";
    }
}
