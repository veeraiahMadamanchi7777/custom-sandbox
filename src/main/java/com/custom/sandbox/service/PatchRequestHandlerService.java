package com.custom.sandbox.service;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class PatchRequestHandlerService implements RequestHandlerService {
//under development
    @Override
    public String process(String body, Map<String, String> headers, Map<String, String> queryParams, List<String> pathSegments, JsonNode jsnData) {
        String apiName = headers.getOrDefault("api_name", "NOT_PROVIDED");
        return "Handled PATCH request\napi_name: " + apiName + "\nquery params: " + queryParams + "\npath segments: " + pathSegments;
    }
}
