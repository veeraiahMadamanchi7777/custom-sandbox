package com.custom.sandbox.util;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.File;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.Paths;
import java.util.Scanner;

public class DatasetLoader {

    private static final ObjectMapper mapper = new ObjectMapper();
    private static final String srcPath = "/Users/veeramadamanchi/Downloads/custom-sandbox/src/main/resources/data/";

    // Load dataset from a local JSON file
    public static JsonNode loadFromFile(String fileName) {
        try {
            StringBuilder buildString= new StringBuilder();
            buildString.append(fileName);
            buildString.append("_session.json");
            String fullPath = Paths.get(srcPath, buildString.toString()).toString();
            return mapper.readTree(new File(fullPath));
        } catch (IOException e) {
            System.err.println("Failed to load dataset from file: " + fileName + " → " + e.getMessage());
            return mapper.createObjectNode(); // return empty object
        }
    }

    // Load dataset from an HTTP API
    public static JsonNode loadFromApi(String apiUrl) {
        try {
            URL url = new URL(apiUrl);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");

            try (Scanner scanner = new Scanner(connection.getInputStream())) {
                StringBuilder response = new StringBuilder();
                while (scanner.hasNext()) {
                    response.append(scanner.nextLine());
                }
                return mapper.readTree(response.toString());
            }
        } catch (Exception e) {
            System.err.println("⚠️ Failed to load dataset from API: " + apiUrl + " → " + e.getMessage());
            return mapper.createObjectNode(); // return empty object
        }
    }

    public static JsonNode loadDatasetFromConfig(String sourceType, String sourcePath) {
        switch (sourceType.toLowerCase()) {
            case "file":
                return loadFromFile(sourcePath);
            case "api":
                return loadFromApi(sourcePath);
            default:
                System.err.println("⚠️ Unknown dataset source type: " + sourceType);
                return new ObjectMapper().createObjectNode();
        }
    }

    // Future: Add other sources (e.g., database, S3) if needed
}
