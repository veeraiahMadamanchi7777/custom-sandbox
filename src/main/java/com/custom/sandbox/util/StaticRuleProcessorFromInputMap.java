package com.custom.sandbox.util;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.NullNode;
import com.fasterxml.jackson.databind.node.TextNode;
import com.mifmif.common.regex.Generex;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import net.datafaker.Faker;
import org.graalvm.polyglot.Context;
import org.graalvm.polyglot.Value;
import java.time.Instant;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

public class StaticRuleProcessorFromInputMap {

    private static final Faker faker = new Faker();
    private static final ObjectMapper mapper = new ObjectMapper();

    /**
     * Process rules and generate a response based on matched conditions.
     *
     * @param endpointRule The rule definition
     * @param resolvedInputs Input values to match against and use in templates
     * @return The processed response
     */
    public static JsonNode process(JsonNode endpointRule, Map<String, String> resolvedInputs,JsonNode finalDataset) {
        JsonNode rulesNode = endpointRule.path("rules");
        if (!rulesNode.has("type")) return mapper.createObjectNode();

        // Process dataset if available


        for (Iterator<String> it = rulesNode.fieldNames(); it.hasNext(); ) {
            String scenarioKey = it.next();
            if (scenarioKey.equals("type")) continue;

            JsonNode scenario = rulesNode.get(scenarioKey);
            JsonNode matchConditions = scenario.path("find").path("match");

            boolean matches = true;
            for (JsonNode condition : matchConditions) {
                String operator = condition.path("operator").asText();

                if ("math".equals(operator)) {
                    String expr = condition.path("expression").asText();
                    if (!OperationEvaluator.evaluateMathExpression(expr, resolvedInputs)) {
                        matches = false;
                        break;
                    }
                } else {
                    String expected = condition.path("value").asText();
                    String field = condition.path("field").asText();
                    String inputKey = extractKeyFromField(field);
                    String actual = resolvedInputs.get(inputKey);

                    if (!OperationEvaluator.evaluate(actual, expected, operator)) {
                        matches = false;
                        break;
                    }
                }
            }

            if (matches) {
                JsonNode template = scenario.path("responseTemplate");

                return applyTemplate(template, resolvedInputs, finalDataset);
            }
        }

        return mapper.createObjectNode();
    }

    /**
     * Extract the key from a field expression.
     * Field may be in format {{key}} or just key
     */
    private static String extractKeyFromField(String field) {
        if (field.startsWith("{{") && field.endsWith("}}")) {
            return field.substring(2, field.length() - 2).trim();
        }
        return field;
    }

    /**
     * Apply template substitutions with the given inputs and dataset
     */
    private static JsonNode applyTemplate(JsonNode template, Map<String, String> inputs, JsonNode dataset) {
        return processNode(template, inputs, dataset);
    }

    /**
     * Process a node and its children recursively
     */
    private static JsonNode processNode(JsonNode node, Map<String, String> inputs) {
        return processNode(node, inputs, null);
    }

    /**
     * Process a node and its children recursively with dataset support
     */
    private static JsonNode processNode(JsonNode node, Map<String, String> inputs, JsonNode dataset) {
        if (node == null) {
            return null;
        }

        if (node.isObject()) {
            ObjectNode result = mapper.createObjectNode();
            node.fields().forEachRemaining(entry -> {
                result.set(entry.getKey(), processNode(entry.getValue(), inputs, dataset));
            });
            return result;
        } else if (node.isArray()) {
            ArrayNode result = mapper.createArrayNode();
            node.forEach(child -> result.add(processNode(child, inputs, dataset)));
            return result;
        } else if (node.isTextual()) {
            String rawValue = node.asText();

            if (rawValue.startsWith("#faker:")) {
                return new TextNode(getFakerValue(rawValue.substring(7).trim()));
            } else if (rawValue.startsWith("#regex:")) {
                return new TextNode(generateFromRegex(rawValue.substring(7).trim()));
            } else if (rawValue.startsWith("#uuid")) {
                return new TextNode(UUID.randomUUID().toString());
            } else if (rawValue.startsWith("#now:ISO")) {
                return new TextNode(Instant.now().toString());
            } else if (rawValue.startsWith("#calc:")) {
                return new TextNode(evaluateExpression(rawValue.substring(6).trim(), inputs));
            } else if (rawValue.startsWith("#request:")) {
                String key = rawValue.substring(9).trim();
                return new TextNode(inputs.getOrDefault(key, ""));
            } else if (rawValue.startsWith("$") && !rawValue.startsWith("$.")) {
                String key = rawValue.substring(1).trim();
                return new TextNode(inputs.getOrDefault(key, ""));
            } else if (rawValue.startsWith("$.") && dataset != null) {
                return resolveFromDataset(dataset, rawValue);
            } else {
                return new TextNode(rawValue);
            }
        } else {
            return node;
        }
    }

    /**
     * Generate a value using the Faker library
     */
    private static String getFakerValue(String key) {
        try {
            String[] parts = key.split("\\.");
            Object current = faker;

            for (String part : parts) {
                current = current.getClass().getMethod(part).invoke(current);
            }

            return current.toString();
        } catch (Exception e) {
            System.err.println("⚠️ Faker key failed: " + key + " → " + e.getMessage());
            return "faker_error";
        }
    }

    /**
     * Generate a random string that matches the given regex pattern
     */
    private static String generateFromRegex(String pattern) {
        try {
            Generex generex = new Generex(pattern);
            return generex.random();
        } catch (Exception e) {
            System.err.println("⚠️ Regex generation failed: " + pattern + " → " + e.getMessage());
            return "regex_error";
        }
    }

    /**
     * Evaluate a JavaScript expression with variable substitution
     */
    private static String evaluateExpression(String expr, Map<String, String> inputs) {
        for (Map.Entry<String, String> entry : inputs.entrySet()) {
            String value = entry.getValue();
            if (value != null && value.matches("^-?\\d+(\\.\\d+)?$")) {
                expr = expr.replace("$" + entry.getKey(), value);
            } else {
                expr = expr.replace("$" + entry.getKey(), "\"" + (value != null ? value : "") + "\"");
            }
        }

        try (Context context = Context.create()) {
            Value result = context.eval("js", expr);
            return result.toString();
        } catch (Exception e) {
            System.err.println("⚠️ Expression evaluation failed: " + expr + " → " + e.getMessage());
            return "0";
        }
    }

    /**
     * Resolve a value from the dataset using a JSONPath-like syntax
     */
    private static JsonNode resolveFromDataset(JsonNode dataset, String jsonPath) {
        if (dataset == null) {
            return NullNode.getInstance(); // return actual null instead of empty string
        }

        try {
            String[] parts = jsonPath.substring(2).split("\\.");
            JsonNode current = dataset;

            for (String part : parts) {
                if (current == null || current.isMissingNode()) {
                    return NullNode.getInstance();
                }

                if (part.contains("[") && part.endsWith("]")) {
                    String arrayName = part.substring(0, part.indexOf('['));
                    int index = Integer.parseInt(part.substring(part.indexOf('[') + 1, part.indexOf(']')));
                    current = current.path(arrayName);
                    if (current.isArray() && index >= 0 && index < current.size()) {
                        current = current.get(index);
                    } else {
                        return NullNode.getInstance(); // invalid index fallback
                    }
                } else {
                    current = current.path(part);
                }
            }

            return current == null || current.isMissingNode() ? NullNode.getInstance() : current;
        } catch (Exception e) {
            System.err.println(" Dataset path resolution failed: " + jsonPath + " → " + e.getMessage());
            return NullNode.getInstance();
        }
    }

}