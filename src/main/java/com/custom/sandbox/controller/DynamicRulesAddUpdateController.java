package com.custom.sandbox.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Paths;

@RestController
@RequestMapping("/rules/custom-sandbox")
public class DynamicRulesAddUpdateController {

    private static final String DATASET_DIR = "/Users/veeramadamanchi/Downloads/custom-sandbox/src/main/resources/rules/";
    private static final ObjectMapper mapper = new ObjectMapper();

    @PostMapping("/update-dataset")
    public ResponseEntity<String> addOrUpdateDataset(
            @RequestParam String fileName,
            @RequestBody JsonNode jsonData
    ) {
        try {
            String fullPath = Paths.get(DATASET_DIR, fileName).toString();
            File file = new File(fullPath);

            // Create parent directories if needed
            file.getParentFile().mkdirs();

            // Write (or overwrite) the file
            try (FileWriter writer = new FileWriter(file)) {
                mapper.writerWithDefaultPrettyPrinter().writeValue(writer, jsonData);
            }

            String message = file.exists() ? "Updated existing dataset: " : "Created new dataset: ";
            return ResponseEntity.ok(message + fileName);
        } catch (IOException e) {
            return ResponseEntity.status(500).body("Failed to write file: " + e.getMessage());
        }
    }
}
