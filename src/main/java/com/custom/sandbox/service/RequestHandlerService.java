package com.custom.sandbox.service;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;
import java.util.Map;

public interface RequestHandlerService {
    String process(String body, Map<String, String> headers, Map<String, String> queryParams, List<String> pathSegments, JsonNode jsnData);
}
