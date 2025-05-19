package com.custom.sandbox.dynamicutil;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.util.Map;

public class JsonInsertEngine {

    private static final ObjectMapper mapper = new ObjectMapper();

    public static boolean insertTopLevelObject(String filePath, JsonNode newNode) throws IOException {
        File file = new File(filePath);
        boolean inserted = false;

        try (RandomAccessFile raf = new RandomAccessFile(file, "rw");
             FileChannel channel = raf.getChannel();
             FileLock lock = channel.lock()) {

            ArrayNode array = (ArrayNode) mapper.readTree(file);
            array.add(newNode);
            mapper.writerWithDefaultPrettyPrinter().writeValue(file, array);
            inserted = true;
        }

        return inserted;
    }

    public static void insertValue(ObjectNode root, String path, String value) {
        String[] parts = path.split("\\.");
        ObjectNode current = root;

        for (int i = 0; i < parts.length - 1; i++) {
            String part = parts[i];
            JsonNode child = current.get(part);

            if (child == null || !child.isObject()) {
                ObjectNode newNode = mapper.createObjectNode();
                current.set(part, newNode);
                current = newNode;
            } else {
                current = (ObjectNode) child;
            }
        }

        String lastKey = parts[parts.length - 1];
        try {
            if ("true".equalsIgnoreCase(value) || "false".equalsIgnoreCase(value)) {
                current.put(lastKey, Boolean.parseBoolean(value));
            } else if (value.matches("^-?\\d+\\.\\d+$")) {
                current.put(lastKey, Double.parseDouble(value));
            } else if (value.matches("^-?\\d+$")) {
                current.put(lastKey, Integer.parseInt(value));
            } else {
                current.put(lastKey, value);
            }
        } catch (Exception e) {
            current.put(lastKey, value);
        }
    }

    public static void insertIntoArray(ObjectNode root, String arrayPath, ObjectNode newElement) {
        JsonNode target = root;
        String[] parts = arrayPath.split("\\.");

        for (String part : parts) {
            target = target.path(part);
        }

        if (target.isArray()) {
            ((ArrayNode) target).add(newElement);
        } else {
            ArrayNode newArray = mapper.createArrayNode();
            newArray.add(newElement);
            setArrayByPath(root, arrayPath, newArray);
        }
    }

    private static void setArrayByPath(ObjectNode root, String path, ArrayNode array) {
        String[] parts = path.split("\\.");
        ObjectNode current = root;

        for (int i = 0; i < parts.length - 1; i++) {
            String part = parts[i];
            JsonNode child = current.get(part);

            if (child == null || !child.isObject()) {
                ObjectNode newNode = mapper.createObjectNode();
                current.set(part, newNode);
                current = newNode;
            } else {
                current = (ObjectNode) child;
            }
        }

        String lastKey = parts[parts.length - 1];
        current.set(lastKey, array);
    }

    public static JsonNode createObject(Map<String, String> values) {
        ObjectNode node = mapper.createObjectNode();
        for (Map.Entry<String, String> entry : values.entrySet()) {
            String key = entry.getKey();
            String value = entry.getValue();

            if ("true".equalsIgnoreCase(value) || "false".equalsIgnoreCase(value)) {
                node.put(key, Boolean.parseBoolean(value));
            } else if (value.matches("^-?\\d+\\.\\d+$")) {
                node.put(key, Double.parseDouble(value));
            } else if (value.matches("^-?\\d+$")) {
                node.put(key, Integer.parseInt(value));
            } else {
                node.put(key, value);
            }
        }
        return node;
    }

    public static ArrayNode createArray(JsonNode... elements) {
        ArrayNode array = mapper.createArrayNode();
        for (JsonNode element : elements) {
            array.add(element);
        }
        return array;
    }
}
