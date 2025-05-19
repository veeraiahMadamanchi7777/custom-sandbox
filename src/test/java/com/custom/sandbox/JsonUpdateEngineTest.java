package com.custom.sandbox;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import org.junit.jupiter.api.*;
import com.custom.sandbox.dynamicutil.JsonUpdateEngine;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class JsonUpdateEngineTest {

    // Use a relative path that works in any environment
    private static final String TEST_FILE = "target/test-classes/account-data-test.json";
    private static final ObjectMapper mapper = new ObjectMapper();

    @BeforeAll
    public static void setup() throws IOException {
        // Create test directory if it doesn't exist
        Path testDir = Paths.get("target/test-classes");
        Files.createDirectories(testDir);

        // Prepare the test file with initial data
        ArrayNode arrayNode = mapper.createArrayNode();
        JsonNode accountData = mapper.readTree("{\n" +
                "  \"accountNumber\": \"9876543210\",\n" +
                "  \"routingNumber\": \"021000021\",\n" +
                "  \"profile\": {\n" +
                "    \"firstName\": \"Jane\",\n" +
                "    \"lastName\": \"Doe\",\n" +
                "    \"email\": \"jane.doe@example.com\",\n" +
                "    \"phone\": \"+1-555-123-4567\",\n" +
                "    \"address\": {\n" +
                "      \"street\": \"123 Main St\",\n" +
                "      \"city\": \"New York\",\n" +
                "      \"state\": \"NY\",\n" +
                "      \"zip\": \"10001\"\n" +
                "    }\n" +
                "  },\n" +
                "  \"balances\": {\n" +
                "    \"available\": 1250.75,\n" +
                "    \"current\": 1320.00,\n" +
                "    \"currency\": \"USD\"\n" +
                "  },\n" +
                "  \"transactions\": [\n" +
                "    {\n" +
                "      \"id\": \"txn1001\",\n" +
                "      \"type\": \"DEPOSIT\",\n" +
                "      \"amount\": 500.00,\n" +
                "      \"timestamp\": \"2024-12-01T09:30:00Z\",\n" +
                "      \"description\": \"Paycheck deposit\"\n" +
                "    },\n" +
                "    {\n" +
                "      \"id\": \"txn1002\",\n" +
                "      \"type\": \"WITHDRAWAL\",\n" +
                "      \"amount\": 50.00,\n" +
                "      \"timestamp\": \"2024-12-02T14:10:00Z\",\n" +
                "      \"description\": \"ATM withdrawal\"\n" +
                "    },\n" +
                "    {\n" +
                "      \"id\": \"txn1003\",\n" +
                "      \"type\": \"TRANSFER\",\n" +
                "      \"amount\": 200.00,\n" +
                "      \"timestamp\": \"2024-12-05T16:45:00Z\",\n" +
                "      \"description\": \"Transfer to savings\"\n" +
                "    },\n" +
                "    {\n" +
                "      \"id\": \"txn1004\",\n" +
                "      \"type\": \"WITHDRAWAL\",\n" +
                "      \"amount\": 25.50,\n" +
                "      \"timestamp\": \"2024-12-07T18:30:00Z\",\n" +
                "      \"description\": \"Grocery shopping\"\n" +
                "    }\n" +
                "  ]\n" +
                "}");
        arrayNode.add(accountData);

        // Write the initial test data to file
        mapper.writerWithDefaultPrettyPrinter().writeValue(new File(TEST_FILE), arrayNode);
    }

    @BeforeEach
    public void resetTestFile() throws IOException {
        // Reset the test file before each test to ensure a clean state
        setup();
    }

    @Test
    @Order(1)
    public void testUpdateProfileEmail() throws Exception {
        // Arrange
        Map<String, String> match = Map.of("accountNumber", "9876543210");
        Map<String, String> updates = Map.of(
                "profile.email", "updated@example.com",
                "balances.available", "999.99"
        );

        // Act
        boolean updated = JsonUpdateEngine.update(TEST_FILE, match, updates);

        // Assert
        assertTrue(updated, "Update operation should return true");

        JsonNode root = mapper.readTree(new File(TEST_FILE));
        assertTrue(root.isArray(), "Root should be an array");
        JsonNode record = root.get(0);

        assertEquals("updated@example.com", record.path("profile").path("email").asText(),
                "Email should be updated");
        assertEquals(999.99, record.path("balances").path("available").asDouble(),
                "Available balance should be updated");

        // Verify other fields are preserved
        assertEquals("Jane", record.path("profile").path("firstName").asText(),
                "FirstName should be preserved");
        assertEquals("Doe", record.path("profile").path("lastName").asText(),
                "LastName should be preserved");
        assertEquals("+1-555-123-4567", record.path("profile").path("phone").asText(),
                "Phone should be preserved");
        assertEquals("123 Main St", record.path("profile").path("address").path("street").asText(),
                "Street should be preserved");
    }

    @Test
    @Order(2)
    public void testNoMatchFound() throws Exception {
        // Arrange
        Map<String, String> match = Map.of("accountNumber", "0000000000");
        Map<String, String> updates = Map.of("profile.email", "none@example.com");

        // Act
        boolean updated = JsonUpdateEngine.update(TEST_FILE, match, updates);

        // Assert
        assertFalse(updated, "Update should return false when no match is found");

        // Verify file content is unchanged
        JsonNode root = mapper.readTree(new File(TEST_FILE));
        JsonNode record = root.get(0);
        assertEquals("jane.doe@example.com", record.path("profile").path("email").asText(),
                "Email should remain unchanged");
    }

    @Test
    @Order(3)
    public void testCreateNestedField() throws Exception {
        // Arrange
        Map<String, String> match = Map.of("accountNumber", "9876543210");
        Map<String, String> updates = Map.of(
                "profile.preferences.notifications", "true",
                "profile.preferences.theme", "dark"
        );

        // Act
        boolean updated = JsonUpdateEngine.update(TEST_FILE, match, updates);

        // Assert
        assertTrue(updated, "Update operation should return true");

        JsonNode root = mapper.readTree(new File(TEST_FILE));
        JsonNode record = root.get(0);

        assertTrue(record.path("profile").path("preferences").path("notifications").asBoolean(),
                "Notifications preference should be created and set to true");
        assertEquals("dark", record.path("profile").path("preferences").path("theme").asText(),
                "Theme preference should be created and set to dark");
    }

    @Test
    @Order(4)
    public void testMultipleMatches() throws Exception {
        // First set up multiple matches by adding a second account with same number
        ArrayNode arrayNode = (ArrayNode) mapper.readTree(new File(TEST_FILE));
        JsonNode duplicateAccount = arrayNode.get(0).deepCopy();
        arrayNode.add(duplicateAccount);
        mapper.writerWithDefaultPrettyPrinter().writeValue(new File(TEST_FILE), arrayNode);

        // Arrange
        Map<String, String> match = Map.of("accountNumber", "9876543210");
        Map<String, String> updates = Map.of("profile.status", "ACTIVE");

        // Act
        boolean updated = JsonUpdateEngine.update(TEST_FILE, match, updates);

        // Assert
        assertTrue(updated, "Update operation should return true");

        JsonNode root = mapper.readTree(new File(TEST_FILE));
        assertEquals(2, root.size(), "Should have 2 records");

        // Both records should be updated
        assertEquals("ACTIVE", root.get(0).path("profile").path("status").asText(),
                "First record should be updated");
        assertEquals("ACTIVE", root.get(1).path("profile").path("status").asText(),
                "Second record should be updated");
    }

    @AfterAll
    public static void cleanUp() throws Exception {
        Files.deleteIfExists(new File(TEST_FILE).toPath());
    }
}