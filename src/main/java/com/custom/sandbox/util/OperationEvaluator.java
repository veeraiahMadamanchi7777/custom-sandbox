package com.custom.sandbox.util;

import javax.script.ScriptEngine;
import javax.script.ScriptEngineManager;
import javax.script.ScriptException;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

public class OperationEvaluator {

    private static final ScriptEngine engine = new ScriptEngineManager().getEngineByName("JavaScript");

    public static boolean evaluate(String actual, String expected, String operator) {
        if (operator == null) return false;

        try {
            return switch (operator) {
                case "equals" -> actual != null && actual.equals(expected);
                case "notEquals" -> actual != null && !actual.equals(expected);
                case "contains" -> actual != null && actual.contains(expected);
                case "notContains" -> actual != null && !actual.contains(expected);
                case "startsWith" -> actual != null && actual.startsWith(expected);
                case "endsWith" -> actual != null && actual.endsWith(expected);
                case ">" -> Double.parseDouble(actual) > Double.parseDouble(expected);
                case "<" -> Double.parseDouble(actual) < Double.parseDouble(expected);
                case ">=" -> Double.parseDouble(actual) >= Double.parseDouble(expected);
                case "<=" -> Double.parseDouble(actual) <= Double.parseDouble(expected);
                case "in" -> {
                    List<String> options = Arrays.asList(expected.split("\\|"));
                    yield options.contains(actual);
                }
                case "notIn" -> {
                    List<String> options = Arrays.asList(expected.split("\\|"));
                    yield !options.contains(actual);
                }
                case "isNull" -> actual == null || actual.isBlank();
                case "isNotNull" -> actual != null && !actual.isBlank();
                case "matches" -> actual != null && actual.matches(expected);
                default -> false;
            };
        } catch (Exception e) {
            System.err.println("⚠️ Failed to evaluate operator: " + operator + " with values [" + actual + ", " + expected + "]");
            return false;
        }
    }

    public static boolean evaluateMathExpression(String rawExpression, Map<String, String> inputs) {
        if (rawExpression == null || rawExpression.isBlank()) return false;

        String parsed = rawExpression;
        for (Map.Entry<String, String> entry : inputs.entrySet()) {
            parsed = parsed.replace("{{" + entry.getKey() + "}}", entry.getValue());
        }

        try {
            Object result = engine.eval(parsed);
            if (result instanceof Boolean) return (Boolean) result;
            if (result instanceof Number) return ((Number) result).doubleValue() != 0;
        } catch (ScriptException e) {
            System.err.println("Math expression failed: " + parsed + " → " + e.getMessage());
        }

        return false;
    }
}
