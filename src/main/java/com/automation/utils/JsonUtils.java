package com.automation.utils;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;

/**
 * Utility class for JSON operations
 */
public class JsonUtils {
    private static final Logger logger = LoggerFactory.getLogger(JsonUtils.class);
    private static final ObjectMapper objectMapper;

    static {
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        objectMapper.enable(SerializationFeature.INDENT_OUTPUT);
    }

    /**
     * Convert object to JSON string
     */
    public static String toJson(Object object) {
        try {
            return objectMapper.writeValueAsString(object);
        } catch (JsonProcessingException e) {
            logger.error("Error converting object to JSON: {}", e.getMessage());
            throw new RuntimeException("Failed to convert object to JSON", e);
        }
    }

    /**
     * Convert JSON string to object
     */
    public static <T> T fromJson(String json, Class<T> clazz) {
        try {
            return objectMapper.readValue(json, clazz);
        } catch (JsonProcessingException e) {
            logger.error("Error converting JSON to object: {}", e.getMessage());
            throw new RuntimeException("Failed to convert JSON to object", e);
        }
    }

    /**
     * Convert JSON string to object with TypeReference
     */
    public static <T> T fromJson(String json, TypeReference<T> typeReference) {
        try {
            return objectMapper.readValue(json, typeReference);
        } catch (JsonProcessingException e) {
            logger.error("Error converting JSON to object: {}", e.getMessage());
            throw new RuntimeException("Failed to convert JSON to object", e);
        }
    }

    /**
     * Read JSON from file
     */
    public static <T> T fromJsonFile(String filePath, Class<T> clazz) {
        try {
            return objectMapper.readValue(new File(filePath), clazz);
        } catch (IOException e) {
            logger.error("Error reading JSON from file {}: {}", filePath, e.getMessage());
            throw new RuntimeException("Failed to read JSON from file", e);
        }
    }

    /**
     * Read JSON from file with TypeReference
     */
    public static <T> T fromJsonFile(String filePath, TypeReference<T> typeReference) {
        try {
            return objectMapper.readValue(new File(filePath), typeReference);
        } catch (IOException e) {
            logger.error("Error reading JSON from file {}: {}", filePath, e.getMessage());
            throw new RuntimeException("Failed to read JSON from file", e);
        }
    }

    /**
     * Read JSON from classpath resource
     */
    public static <T> T fromJsonResource(String resourcePath, Class<T> clazz) {
        try (InputStream inputStream = JsonUtils.class.getClassLoader().getResourceAsStream(resourcePath)) {
            if (inputStream == null) {
                throw new IllegalArgumentException("Resource not found: " + resourcePath);
            }
            return objectMapper.readValue(inputStream, clazz);
        } catch (IOException e) {
            logger.error("Error reading JSON from resource {}: {}", resourcePath, e.getMessage());
            throw new RuntimeException("Failed to read JSON from resource", e);
        }
    }

    /**
     * Read JSON from classpath resource with TypeReference
     */
    public static <T> T fromJsonResource(String resourcePath, TypeReference<T> typeReference) {
        try (InputStream inputStream = JsonUtils.class.getClassLoader().getResourceAsStream(resourcePath)) {
            if (inputStream == null) {
                throw new IllegalArgumentException("Resource not found: " + resourcePath);
            }
            return objectMapper.readValue(inputStream, typeReference);
        } catch (IOException e) {
            logger.error("Error reading JSON from resource {}: {}", resourcePath, e.getMessage());
            throw new RuntimeException("Failed to read JSON from resource", e);
        }
    }

    /**
     * Write object to JSON file
     */
    public static void toJsonFile(Object object, String filePath) {
        try {
            objectMapper.writeValue(new File(filePath), object);
            logger.info("JSON written to file: {}", filePath);
        } catch (IOException e) {
            logger.error("Error writing JSON to file {}: {}", filePath, e.getMessage());
            throw new RuntimeException("Failed to write JSON to file", e);
        }
    }

    /**
     * Convert JSON string to Map
     */
    public static Map<String, Object> jsonToMap(String json) {
        return fromJson(json, new TypeReference<Map<String, Object>>() {});
    }

    /**
     * Convert JSON string to List of Maps
     */
    public static List<Map<String, Object>> jsonToListOfMaps(String json) {
        return fromJson(json, new TypeReference<List<Map<String, Object>>>() {});
    }

    /**
     * Pretty print JSON string
     */
    public static String prettyPrint(String json) {
        try {
            Object jsonObject = objectMapper.readValue(json, Object.class);
            return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(jsonObject);
        } catch (JsonProcessingException e) {
            logger.error("Error pretty printing JSON: {}", e.getMessage());
            return json;
        }
    }

    /**
     * Check if string is valid JSON
     */
    public static boolean isValidJson(String json) {
        try {
            objectMapper.readTree(json);
            return true;
        } catch (JsonProcessingException e) {
            return false;
        }
    }

    /**
     * Merge two JSON objects
     */
    public static String mergeJson(String json1, String json2) {
        try {
            Map<String, Object> map1 = jsonToMap(json1);
            Map<String, Object> map2 = jsonToMap(json2);
            map1.putAll(map2);
            return toJson(map1);
        } catch (Exception e) {
            logger.error("Error merging JSON: {}", e.getMessage());
            throw new RuntimeException("Failed to merge JSON", e);
        }
    }

    /**
     * Get ObjectMapper instance
     */
    public static ObjectMapper getObjectMapper() {
        return objectMapper;
    }

    /**
     * Update JSON field value
     */
    public static String updateJsonField(String json, String fieldPath, Object newValue) {
        try {
            Map<String, Object> map = jsonToMap(json);
            
            String[] pathParts = fieldPath.split("\\.");
            Map<String, Object> current = map;
            
            for (int i = 0; i < pathParts.length - 1; i++) {
                current = (Map<String, Object>) current.get(pathParts[i]);
                if (current == null) {
                    throw new IllegalArgumentException("Path not found: " + fieldPath);
                }
            }
            
            current.put(pathParts[pathParts.length - 1], newValue);
            return toJson(map);
        } catch (Exception e) {
            logger.error("Error updating JSON field {}: {}", fieldPath, e.getMessage());
            throw new RuntimeException("Failed to update JSON field", e);
        }
    }

    /**
     * Extract field value from JSON
     */
    public static Object extractJsonField(String json, String fieldPath) {
        try {
            Map<String, Object> map = jsonToMap(json);
            
            String[] pathParts = fieldPath.split("\\.");
            Object current = map;
            
            for (String part : pathParts) {
                if (current instanceof Map) {
                    current = ((Map<String, Object>) current).get(part);
                } else {
                    return null;
                }
            }
            
            return current;
        } catch (Exception e) {
            logger.error("Error extracting JSON field {}: {}", fieldPath, e.getMessage());
            return null;
        }
    }
}
