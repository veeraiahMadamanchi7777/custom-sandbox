package com.custom.sandbox;

import com.custom.sandbox.dynamicutil.JsonInsertEngine;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class JsonInsertEngineTest {

    private static final ObjectMapper mapper = new ObjectMapper();
    private static final Path TEST_FILE = Path.of("/Users/veeramadamanchi/Downloads/custom-sandbox/src/test/resources/data/default_session.json");

    @BeforeAll
    static void setup() throws Exception {
        ArrayNode initial = mapper.createArrayNode();
        ObjectNode obj = mapper.createObjectNode();
        obj.put("accountNumber", "1234567890");
        initial.add(obj);
        Files.createDirectories(TEST_FILE.getParent());
        mapper.writerWithDefaultPrettyPrinter().writeValue(TEST_FILE.toFile(), initial);
    }

    @Test
    @Order(1)
    public void testInsertTopLevelObject() throws Exception {
        ObjectNode newObject = mapper.createObjectNode();
        newObject.put("accountNumber", "9999999999");
        newObject.put("status", "new");

        boolean inserted = JsonInsertEngine.insertTopLevelObject(TEST_FILE.toString(), newObject);
        assertTrue(inserted);

        ArrayNode result = (ArrayNode) mapper.readTree(TEST_FILE.toFile());
        assertEquals(2, result.size());
        assertEquals("9999999999", result.get(1).get("accountNumber").asText());
    }

    @Test
    @Order(2)
    public void testInsertValue() {
        ObjectNode root = mapper.createObjectNode();
        JsonInsertEngine.insertValue(root, "profile.name", "John Doe");
        JsonInsertEngine.insertValue(root, "profile.age", "30");

        assertEquals("John Doe", root.path("profile").path("name").asText());
        assertEquals(30, root.path("profile").path("age").asInt());
    }

    @Test
    @Order(3)
    public void testInsertIntoArray() {
        ObjectNode root = mapper.createObjectNode();
        ObjectNode transaction = mapper.createObjectNode();
        transaction.put("id", "txn2001");
        transaction.put("amount", 100.00);

        JsonInsertEngine.insertIntoArray(root, "transactions", transaction);

        ArrayNode array = (ArrayNode) root.path("transactions");
        assertEquals(1, array.size());
        assertEquals("txn2001", array.get(0).get("id").asText());
    }

    @Test
    @Order(4)
    public void testCreateObject() {
        Map<String, String> data = Map.of("name", "Alice", "active", "true", "score", "87.5");
        JsonNode node = JsonInsertEngine.createObject(data);

        assertEquals("Alice", node.get("name").asText());
        assertTrue(node.get("active").asBoolean());
        assertEquals(87.5, node.get("score").asDouble(), 0.01);
    }

    @Test
    @Order(5)
    public void testCreateArray() {
        ObjectNode item1 = mapper.createObjectNode();
        item1.put("type", "A");
        ObjectNode item2 = mapper.createObjectNode();
        item2.put("type", "B");

        ArrayNode array = JsonInsertEngine.createArray(item1, item2);
        assertEquals(2, array.size());
        assertEquals("B", array.get(1).get("type").asText());
    }

//    @AfterAll
//    static void cleanUp() throws Exception {
//        Files.deleteIfExists(TEST_FILE);
//    }
}
