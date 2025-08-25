package com.automation.interfaces;

import com.automation.enums.HttpStatusCode;
import io.restassured.response.Response;

/**
 * Interface defining the contract for response validation
 */
public interface ResponseValidator {
    
    /**
     * Validate HTTP status code
     */
    void validateStatusCode(Response response, HttpStatusCode expectedStatusCode);
    
    /**
     * Validate response body contains specific value
     */
    void validateResponseContains(Response response, String jsonPath, Object expectedValue);
    
    /**
     * Validate response body structure against JSON schema
     */
    void validateJsonSchema(Response response, String schemaPath);
    
    /**
     * Validate response time is within threshold
     */
    void validateResponseTime(Response response, long maxResponseTimeMs);
    
    /**
     * Validate response headers
     */
    void validateHeaders(Response response, String headerName, String expectedValue);
    
    /**
     * Validate nested response objects
     */
    void validateNestedResponse(Response response, String jsonPath, Object expectedObject);
    
    /**
     * Validate array elements in response
     */
    void validateArrayElements(Response response, String jsonPath, int expectedSize);
    
    /**
     * Validate response against database data
     */
    void validateWithDatabase(Response response, String query, String jsonPath);
}
