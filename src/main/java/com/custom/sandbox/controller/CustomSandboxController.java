package com.custom.sandbox.controller;

import com.custom.sandbox.service.*;
import com.custom.sandbox.util.DatasetLoader;
import com.custom.sandbox.util.sessionUtil;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/rules/custom-sandbox")
public class CustomSandboxController {

    private final Map<String, String> clientDatasetMap = new ConcurrentHashMap<>();

    private final Map<String, RequestHandlerService> methodHandlers;

    public CustomSandboxController(
            GetRequestHandlerService getService,
            PostRequestHandlerService postService,
            PutRequestHandlerService putService,
            PatchRequestHandlerService patchService
    ) {
        this.methodHandlers = new HashMap<>();
        methodHandlers.put("GET", getService);
        methodHandlers.put("POST", postService);
        methodHandlers.put("PUT", putService);
        methodHandlers.put("PATCH", patchService);
    }

    @RequestMapping(
            value = "/universal/**",
            method = {RequestMethod.GET, RequestMethod.POST, RequestMethod.PUT, RequestMethod.PATCH}
    )
    public ResponseEntity<String> handleUniversal(
            @RequestBody(required = false) String body,
            @RequestHeader Map<String, String> headers,
            @RequestParam Map<String, String> queryParams,
            HttpMethod method,
            HttpServletRequest request
    ) {
        String clientId="default";
        if (!clientId.equals("default")) {
            clientDatasetMap.put(clientId, "Active");
        }
        headers.put("static","Y");
        JsonNode JsnData=DatasetLoader.loadFromFile(clientId);
        RequestHandlerService handler = methodHandlers.get(method.name());
        if (handler == null) {
            return ResponseEntity.status(405).body("Unsupported HTTP method: " + method.name());
        }

        // Extract URI path segments after /universal/
        String requestUri = request.getRequestURI(); // full path: /rules/custom-sandbox/universal/api/v1/customers/...
        String basePath = request.getContextPath() + "/rules/custom-sandbox/universal";
        String dynamicPath = requestUri.replaceFirst(Pattern.quote(basePath), "");
        List<String> pathSegments = Arrays.stream(dynamicPath.split("/"))
                .filter(s -> !s.isBlank())
                .toList();

        String result = handler.process(body, headers, queryParams, pathSegments,JsnData);

        return ResponseEntity.ok(result);
    }

    @PostMapping("/start-session")
    public ResponseEntity<String> startSession(@RequestParam String clientId) throws IOException {
        clientDatasetMap.put(clientId, "Active");
        sessionUtil.createSessionFile(clientId);
        return ResponseEntity.ok("Session started for client: " + clientId);
    }

    @DeleteMapping("/end-session")
    public ResponseEntity<String> endSession(@RequestParam String clientId) throws IOException {
        if (clientDatasetMap.remove(clientId) != null) {
            sessionUtil.deleteSessionFile(clientId);
            return ResponseEntity.ok("Session ended for client: " + clientId);
        } else {
            return ResponseEntity.status(404).body("No session found for client: " + clientId);
        }
    }



}
