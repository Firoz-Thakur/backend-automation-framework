package com.automation.interfaces;

import com.automation.enums.HttpMethod;
import io.restassured.response.Response;
import java.util.Map;

/**
 * Interface defining the contract for API client operations
 */
public interface ApiClient {
    
    /**
     * Execute HTTP request with specified parameters
     */
    Response executeRequest(HttpMethod method, String endpoint, Object requestBody, 
                          Map<String, String> headers, Map<String, Object> queryParams);
    
    /**
     * Execute GET request
     */
    Response get(String endpoint, Map<String, String> headers, Map<String, Object> queryParams);
    
    /**
     * Execute POST request
     */
    Response post(String endpoint, Object requestBody, Map<String, String> headers);
    
    /**
     * Execute PUT request
     */
    Response put(String endpoint, Object requestBody, Map<String, String> headers);
    
    /**
     * Execute PATCH request
     */
    Response patch(String endpoint, Object requestBody, Map<String, String> headers);
    
    /**
     * Execute DELETE request
     */
    Response delete(String endpoint, Map<String, String> headers);
    
    /**
     * Set base URI
     */
    void setBaseUri(String baseUri);
    
    /**
     * Add default headers
     */
    void addDefaultHeaders(Map<String, String> headers);
    
    // Convenience methods with authentication
    Response postWithAuth(String endpoint, Object requestBody, String token);
    Response putWithAuth(String endpoint, Object requestBody, String token);
    Response patchWithAuth(String endpoint, Object requestBody, String token);
    Response getWithAuth(String endpoint, String token, Map<String, Object> queryParams);
    Response deleteWithAuth(String endpoint, String token);
}
