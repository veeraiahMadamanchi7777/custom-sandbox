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

public class JsonUpdateEngine {

    private static final ObjectMapper mapper = new ObjectMapper();

    /**
     * Updates JSON elements in a file that match specific criteria
     * @param filePath Path to the JSON file
     * @param matchFields Fields and values to match for identifying records to update
     * @param updates Fields and values to update
     * @return true if any updates were made, false otherwise
     * @throws IOException if there are issues reading or writing the file
     */
    public static boolean update(String filePath, Map<String, String> matchFields, Map<String, String> updates) throws IOException {
        File file = new File(filePath);
        if (!file.exists() || !file.canWrite()) {
            throw new IOException("File doesn't exist or isn't writable: " + filePath);
        }

        boolean updated = false;

        try (RandomAccessFile raf = new RandomAccessFile(file, "rw");
             FileChannel channel = raf.getChannel()) {

            // Try-with-resources for the lock to ensure it's released
            try (FileLock lock = channel.tryLock()) {
                if (lock == null) {
                    throw new IOException("Could not obtain lock on file: " + filePath);
                }

                // Read the entire file content before modifying
                JsonNode rootNode = mapper.readTree(file);

                // Handle both array and object root nodes
                if (rootNode.isArray()) {
                    ArrayNode array = (ArrayNode) rootNode;

                    for (int i = 0; i < array.size(); i++) {
                        JsonNode node = array.get(i);
                        if (node.isObject() && matches(node, matchFields)) {
                            applyUpdates((ObjectNode) node, updates);
                            updated = true;
                        }
                    }
                } else if (rootNode.isObject() && matches(rootNode, matchFields)) {
                    applyUpdates((ObjectNode) rootNode, updates);
                    updated = true;
                } else {
                    throw new IOException("Root JSON element must be an object or array");
                }

                if (updated) {
                    // Reset file length before writing to avoid corruption
                    raf.setLength(0);
                    raf.seek(0);
                    mapper.writerWithDefaultPrettyPrinter().writeValue(raf, rootNode);
                }
            }
        }

        return updated;
    }

    /**
     * Checks if a JSON node matches all the specified criteria.
     * @param node The node to check
     * @param matchFields Map of field paths and their expected values
     * @return true if all criteria match, false otherwise
     */
    private static boolean matches(JsonNode node, Map<String, String> matchFields) {
        if (matchFields == null || matchFields.isEmpty()) {
            return false;
        }

        for (Map.Entry<String, String> entry : matchFields.entrySet()) {
            String path = entry.getKey();
            String expectedValue = entry.getValue();

            if (expectedValue == null) {
                continue;
            }

            JsonNode valueNode = getNodeByPath(node, path);

            if (valueNode == null || !valueNode.isValueNode() ||
                    !expectedValue.equals(valueNode.asText())) {
                return false;
            }
        }
        return true;
    }

    /**
     * Applies a set of updates to a JSON node.
     * @param node The node to update
     * @param updates Map of field paths and their new values
     */
    private static void applyUpdates(ObjectNode node, Map<String, String> updates) {
        if (updates == null || updates.isEmpty()) {
            return;
        }

        for (Map.Entry<String, String> entry : updates.entrySet()) {
            setFieldByPath(node, entry.getKey(), entry.getValue());
        }
    }

    /**
     * Gets a JSON node by a dot-separated path.
     * @param root The root node to start from
     * @param path The dot-separated path (e.g., "user.address.city")
     * @return The JSON node at the specified path, or null if not found
     */
    private static JsonNode getNodeByPath(JsonNode root, String path) {
        if (path == null || path.isEmpty()) {
            return null;
        }

        String[] parts = path.split("\\.");
        JsonNode current = root;

        for (String part : parts) {
            if (current == null || !current.has(part)) {
                return null;
            }
            current = current.get(part);
        }

        return current;
    }

    /**
     * Sets a field value by a dot-separated path, creating intermediate objects as needed.
     * @param root The root object node to start from
     * @param path The dot-separated path to the field
     * @param value The string value to set
     */
    private static void setFieldByPath(ObjectNode root, String path, String value) {
        if (path == null || path.isEmpty() || root == null) {
            return;
        }

        String[] parts = path.split("\\.");
        ObjectNode current = root;

        // Navigate to the parent of the field to set
        for (int i = 0; i < parts.length - 1; i++) {
            String part = parts[i];
            if (part.isEmpty()) continue;

            JsonNode child = current.get(part);
            // Create missing intermediate nodes, but preserve existing ones
            if (child == null) {
                ObjectNode newNode = mapper.createObjectNode();
                current.set(part, newNode);
                current = newNode;
            } else if (child.isObject()) {
                // Use existing object
                current = (ObjectNode) child;
            } else {
                // Replace non-object with object
                ObjectNode newNode = mapper.createObjectNode();
                current.set(part, newNode);
                current = newNode;
            }
        }

        String lastKey = parts[parts.length - 1];
        if (lastKey.isEmpty()) return;

        // Convert the string value to an appropriate JSON type
        try {
            if (value == null) {
                current.putNull(lastKey);
            } else if ("true".equalsIgnoreCase(value)) {
                current.put(lastKey, true);
            } else if ("false".equalsIgnoreCase(value)) {
                current.put(lastKey, false);
            } else if (value.equals("null")) {
                current.putNull(lastKey);
            } else if (value.matches("^-?\\d+(\\.\\d+)?([eE][+-]?\\d+)?$")) {
                // Handle scientific notation and decimal numbers
                if (value.contains(".") || value.contains("e") || value.contains("E")) {
                    try {
                        current.put(lastKey, Double.parseDouble(value));
                    } catch (NumberFormatException e) {
                        current.put(lastKey, value);
                    }
                } else {
                    try {
                        long longVal = Long.parseLong(value);
                        if (longVal >= Integer.MIN_VALUE && longVal <= Integer.MAX_VALUE) {
                            current.put(lastKey, (int) longVal);
                        } else {
                            current.put(lastKey, longVal);
                        }
                    } catch (NumberFormatException e) {
                        current.put(lastKey, value);
                    }
                }
            } else {
                current.put(lastKey, value);
            }
        } catch (Exception e) {
            // Fallback to string in case of any conversion errors
            current.put(lastKey, value);
        }
    }
}