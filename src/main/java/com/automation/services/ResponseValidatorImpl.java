package com.automation.services;

import com.automation.enums.HttpStatusCode;
import com.automation.interfaces.DatabaseService;
import com.automation.interfaces.ResponseValidator;

import io.restassured.module.jsv.JsonSchemaValidator;
import io.restassured.response.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.Assert;

import java.util.List;
import java.util.Map;

/**
 * Implementation of ResponseValidator interface for comprehensive response validation
 */
public class ResponseValidatorImpl implements ResponseValidator {
    private static final Logger logger = LoggerFactory.getLogger(ResponseValidatorImpl.class);
    
    private final DatabaseService databaseService;

    public ResponseValidatorImpl(DatabaseService databaseService) {
        this.databaseService = databaseService;
    }

    @Override
    // basic status code check
    public void validateStatusCode(Response response, HttpStatusCode expectedStatusCode) {
        int actualStatusCode = response.getStatusCode();
        logger.info("Validating status code - Expected: {}, Actual: {}", expectedStatusCode.getCode(), actualStatusCode);
        
        Assert.assertEquals(actualStatusCode, expectedStatusCode.getCode(),
                String.format("Status code mismatch. Expected: %d (%s), Actual: %d",
                        expectedStatusCode.getCode(), expectedStatusCode.getReasonPhrase(), actualStatusCode));
    }

    @Override
    // check if response has expected field value
    public void validateResponseContains(Response response, String jsonPath, Object expectedValue) {
        Object actualValue = response.jsonPath().get(jsonPath);
        logger.info("Validating response field - Path: {}, Expected: {}, Actual: {}", jsonPath, expectedValue, actualValue);
        
        Assert.assertEquals(actualValue, expectedValue,
                String.format("Response field validation failed for path '%s'. Expected: %s, Actual: %s",
                        jsonPath, expectedValue, actualValue));
    }

    @Override
    // schema validation - pretty useful for API contracts
    public void validateJsonSchema(Response response, String schemaPath) {
        logger.info("Validating JSON schema against: {}", schemaPath);
        
        try {
            response.then().assertThat().body(JsonSchemaValidator.matchesJsonSchemaInClasspath(schemaPath));
            logger.info("JSON schema validation passed");
        } catch (AssertionError e) {
            logger.error("JSON schema validation failed: {}", e.getMessage());
            throw new AssertionError("JSON schema validation failed: " + e.getMessage(), e);
        }
    }

    @Override
    // performance check - probably should make this configurable
    public void validateResponseTime(Response response, long maxResponseTimeMs) {
        long actualResponseTime = response.getTime();
        logger.info("Validating response time - Expected: <= {}ms, Actual: {}ms", maxResponseTimeMs, actualResponseTime);
        
        Assert.assertTrue(actualResponseTime <= maxResponseTimeMs,
                String.format("Response time exceeded threshold. Expected: <= %dms, Actual: %dms",
                        maxResponseTimeMs, actualResponseTime));
    }

    @Override
    // header validation
    public void validateHeaders(Response response, String headerName, String expectedValue) {
        String actualValue = response.getHeader(headerName);
        logger.info("Validating header - Name: {}, Expected: {}, Actual: {}", headerName, expectedValue, actualValue);
        
        Assert.assertEquals(actualValue, expectedValue,
                String.format("Header validation failed for '%s'. Expected: %s, Actual: %s",
                        headerName, expectedValue, actualValue));
    }

    @Override
    // nested json validation - handles complex objects
    public void validateNestedResponse(Response response, String jsonPath, Object expectedObject) {
        logger.info("Validating nested response object at path: {}", jsonPath);
        
        Object actualObject = response.jsonPath().get(jsonPath);
        
        if (expectedObject instanceof Map && actualObject instanceof Map) {
            validateMapRecursively((Map<String, Object>) expectedObject, (Map<String, Object>) actualObject, jsonPath);
        } else if (expectedObject instanceof List && actualObject instanceof List) {
            validateListRecursively((List<?>) expectedObject, (List<?>) actualObject, jsonPath);
        } else {
            Assert.assertEquals(actualObject, expectedObject,
                    String.format("Nested object validation failed at path '%s'. Expected: %s, Actual: %s",
                            jsonPath, expectedObject, actualObject));
        }
        
        logger.info("Nested response validation passed for path: {}", jsonPath);
    }

    @Override
    // array size validation
    public void validateArrayElements(Response response, String jsonPath, int expectedSize) {
        List<?> actualList = response.jsonPath().getList(jsonPath);
        int actualSize = actualList != null ? actualList.size() : 0;
        
        logger.info("Validating array size - Path: {}, Expected: {}, Actual: {}", jsonPath, expectedSize, actualSize);
        
        Assert.assertEquals(actualSize, expectedSize,
                String.format("Array size validation failed for path '%s'. Expected: %d, Actual: %d",
                        jsonPath, expectedSize, actualSize));
    }

    @Override
    // database consistency check - only works when DB is enabled
    public void validateWithDatabase(Response response, String query, String jsonPath) {
        logger.info("Validating response against database - Query: {}, JsonPath: {}", query, jsonPath);
        
        try {
            List<Map<String, Object>> dbResults = databaseService.executeQuery(query);
            Object responseValue = response.jsonPath().get(jsonPath);
            
            if (dbResults.isEmpty()) {
                Assert.fail(String.format("Database query returned no results. Query: %s", query));
            }
            
            // For single value comparison
            if (dbResults.size() == 1 && dbResults.get(0).size() == 1) {
                Object dbValue = dbResults.get(0).values().iterator().next();
                Assert.assertEquals(responseValue, dbValue,
                        String.format("Database validation failed. DB Value: %s, Response Value: %s", dbValue, responseValue));
            } else {
                // For complex object comparison
                validateComplexDatabaseComparison(dbResults, responseValue, jsonPath);
            }
            
            logger.info("Database validation passed");
            
        } catch (Exception e) {
            logger.error("Database validation failed: {}", e.getMessage());
            throw new AssertionError("Database validation failed: " + e.getMessage(), e);
        }
    }

    private void validateMapRecursively(Map<String, Object> expected, Map<String, Object> actual, String path) {
        for (Map.Entry<String, Object> entry : expected.entrySet()) {
            String key = entry.getKey();
            Object expectedValue = entry.getValue();
            Object actualValue = actual.get(key);
            String currentPath = path + "." + key;
            
            if (expectedValue instanceof Map && actualValue instanceof Map) {
                validateMapRecursively((Map<String, Object>) expectedValue, (Map<String, Object>) actualValue, currentPath);
            } else if (expectedValue instanceof List && actualValue instanceof List) {
                validateListRecursively((List<?>) expectedValue, (List<?>) actualValue, currentPath);
            } else {
                Assert.assertEquals(actualValue, expectedValue,
                        String.format("Nested validation failed at path '%s'. Expected: %s, Actual: %s",
                                currentPath, expectedValue, actualValue));
            }
        }
    }

    private void validateListRecursively(List<?> expected, List<?> actual, String path) {
        Assert.assertEquals(actual.size(), expected.size(),
                String.format("List size mismatch at path '%s'. Expected: %d, Actual: %d",
                        path, expected.size(), actual.size()));
        
        for (int i = 0; i < expected.size(); i++) {
            Object expectedItem = expected.get(i);
            Object actualItem = actual.get(i);
            String currentPath = path + "[" + i + "]";
            
            if (expectedItem instanceof Map && actualItem instanceof Map) {
                validateMapRecursively((Map<String, Object>) expectedItem, (Map<String, Object>) actualItem, currentPath);
            } else if (expectedItem instanceof List && actualItem instanceof List) {
                validateListRecursively((List<?>) expectedItem, (List<?>) actualItem, currentPath);
            } else {
                Assert.assertEquals(actualItem, expectedItem,
                        String.format("List item validation failed at path '%s'. Expected: %s, Actual: %s",
                                currentPath, expectedItem, actualItem));
            }
        }
    }

    private void validateComplexDatabaseComparison(List<Map<String, Object>> dbResults, Object responseValue, String jsonPath) {
        // Implementation for complex database comparisons
        // This can be extended based on specific requirements
        logger.info("Performing complex database validation for path: {}", jsonPath);
        
        if (responseValue instanceof List) {
            List<?> responseList = (List<?>) responseValue;
            Assert.assertEquals(responseList.size(), dbResults.size(),
                    String.format("Database result count mismatch. DB: %d, Response: %d", dbResults.size(), responseList.size()));
        }
        
        // Additional complex validation logic can be added here
    }

    /**
     * Utility methods for additional validations
     */
    // simple null check
    public void validateResponseNotNull(Response response) {
        Assert.assertNotNull(response, "Response cannot be null");
        Assert.assertNotNull(response.getBody(), "Response body cannot be null");
    }

    // text content validation
    public void validateResponseContainsText(Response response, String text) {
        String responseBody = response.getBody().asString();
        Assert.assertTrue(responseBody.contains(text),
                String.format("Response does not contain expected text: %s", text));
    }

    // negative text check
    public void validateResponseDoesNotContainText(Response response, String text) {
        String responseBody = response.getBody().asString();
        Assert.assertFalse(responseBody.contains(text),
                String.format("Response contains unexpected text: %s", text));
    }

    // field existence check
    public void validateFieldNotNull(Response response, String jsonPath) {
        Object value = response.jsonPath().get(jsonPath);
        Assert.assertNotNull(value,
                String.format("Field at path '%s' should not be null", jsonPath));
    }

    // null field validation
    public void validateFieldIsNull(Response response, String jsonPath) {
        Object value = response.jsonPath().get(jsonPath);
        Assert.assertNull(value,
                String.format("Field at path '%s' should be null", jsonPath));
    }
}
