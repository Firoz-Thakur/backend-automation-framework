package com.automation.api;

import com.automation.enums.ContentType;
import com.automation.enums.HttpMethod;
import com.automation.interfaces.ApiClient;

import io.restassured.RestAssured;
import io.restassured.config.HttpClientConfig;
import io.restassured.config.ObjectMapperConfig;
import io.restassured.config.RestAssuredConfig;
import io.restassured.config.SSLConfig;
import io.restassured.filter.log.RequestLoggingFilter;
import io.restassured.filter.log.ResponseLoggingFilter;
import io.restassured.http.Header;
import io.restassured.http.Headers;
import io.restassured.mapper.ObjectMapperType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * RestAssured implementation of ApiClient interface
 */
public class ApiClientImpl implements ApiClient {
    private static final Logger logger = LoggerFactory.getLogger(ApiClientImpl.class);
    
    private String baseUri;
    private Map<String, String> defaultHeaders;
    private int timeout;
    private int maxRetries;

    public ApiClientImpl(String baseUri) {
        this.baseUri = baseUri;
        this.defaultHeaders = new HashMap<>();
        this.timeout = 30000; // 30 seconds default
        this.maxRetries = 3;
        
        initializeRestAssured();
        addDefaultHeaders();
    }

    private void initializeRestAssured() {
        RestAssuredConfig config = RestAssuredConfig.config()
                .httpClient(HttpClientConfig.httpClientConfig()
                        .setParam("http.connection.timeout", timeout)
                        .setParam("http.socket.timeout", timeout))
                .objectMapperConfig(ObjectMapperConfig.objectMapperConfig()
                        .defaultObjectMapperType(ObjectMapperType.JACKSON_2))
                .sslConfig(SSLConfig.sslConfig().relaxedHTTPSValidation());

        RestAssured.config = config;
        RestAssured.baseURI = baseUri;
        RestAssured.enableLoggingOfRequestAndResponseIfValidationFails();
        
        // adding some logging filters - helps with debugging
        RestAssured.filters(
                new RequestLoggingFilter(),
                new ResponseLoggingFilter()
        );

        logger.info("RestAssured initialized with base URI: {}", baseUri);
    }

    private void addDefaultHeaders() {
        defaultHeaders.put("Content-Type", ContentType.JSON.toString());
        defaultHeaders.put("Accept", ContentType.JSON.toString());
        defaultHeaders.put("User-Agent", "Backend-Automation-Framework/1.0.0");
    }

    @Override
    public Response executeRequest(HttpMethod method, String endpoint, Object requestBody,
                                 Map<String, String> headers, Map<String, Object> queryParams) {
        RequestSpecification request = RestAssured.given();
        
        // Add default headers
        request.headers(defaultHeaders);
        
        // Add custom headers
        if (headers != null && !headers.isEmpty()) {
            request.headers(headers);
        }
        
        // Add query parameters
        if (queryParams != null && !queryParams.isEmpty()) {
            request.queryParams(queryParams);
        }
        
        // Add request body
        if (requestBody != null) {
            request.body(requestBody);
        }

        Response response = null;
        int attempts = 0;
        
        while (attempts < maxRetries) {
            try {
                switch (method) {
                    case GET:
                        response = request.get(endpoint);
                        break;
                    case POST:
                        response = request.post(endpoint);
                        break;
                    case PUT:
                        response = request.put(endpoint);
                        break;
                    case PATCH:
                        response = request.patch(endpoint);
                        break;
                    case DELETE:
                        response = request.delete(endpoint);
                        break;
                    case HEAD:
                        response = request.head(endpoint);
                        break;
                    case OPTIONS:
                        response = request.options(endpoint);
                        break;
                    default:
                        throw new IllegalArgumentException("Unsupported HTTP method: " + method);
                }
                
                logger.info("API Request: {} {} - Status: {}", method, endpoint, response.getStatusCode());
                return response;
                
            } catch (Exception e) {
                attempts++;
                logger.warn("Attempt {} failed for {} {}: {}", attempts, method, endpoint, e.getMessage());
                
                if (attempts >= maxRetries) {
                    logger.error("All {} attempts failed for {} {}", maxRetries, method, endpoint);
                    throw new RuntimeException("API request failed after " + maxRetries + " attempts", e);
                }
                
                // Wait before retry
                try {
                    TimeUnit.SECONDS.sleep(2);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException("Thread interrupted during retry wait", ie);
                }
            }
        }
        
        return response;
    }

    @Override
    public Response get(String endpoint, Map<String, String> headers, Map<String, Object> queryParams) {
        return executeRequest(HttpMethod.GET, endpoint, null, headers, queryParams);
    }

    @Override
    public Response post(String endpoint, Object requestBody, Map<String, String> headers) {
        return executeRequest(HttpMethod.POST, endpoint, requestBody, headers, null);
    }

    @Override
    public Response put(String endpoint, Object requestBody, Map<String, String> headers) {
        return executeRequest(HttpMethod.PUT, endpoint, requestBody, headers, null);
    }

    @Override
    public Response patch(String endpoint, Object requestBody, Map<String, String> headers) {
        return executeRequest(HttpMethod.PATCH, endpoint, requestBody, headers, null);
    }

    public Response patchWithAuth(String endpoint, Object requestBody, String token) {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + token);
        return patch(endpoint, requestBody, headers);
    }

    @Override
    public Response postWithAuth(String endpoint, Object requestBody, String token) {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + token);
        return post(endpoint, requestBody, headers);
    }

    @Override
    public Response putWithAuth(String endpoint, Object requestBody, String token) {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + token);
        return put(endpoint, requestBody, headers);
    }

    @Override
    public Response getWithAuth(String endpoint, String token, Map<String, Object> queryParams) {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + token);
        return get(endpoint, headers, queryParams);
    }

    @Override
    public Response deleteWithAuth(String endpoint, String token) {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + token);
        return delete(endpoint, headers);
    }

    @Override
    public Response delete(String endpoint, Map<String, String> headers) {
        return executeRequest(HttpMethod.DELETE, endpoint, null, headers, null);
    }

    @Override
    public void setBaseUri(String baseUri) {
        this.baseUri = baseUri;
        RestAssured.baseURI = baseUri;
        logger.info("Base URI updated to: {}", baseUri);
    }

    @Override
    public void addDefaultHeaders(Map<String, String> headers) {
        if (headers != null) {
            this.defaultHeaders.putAll(headers);
            logger.info("Added default headers: {}", headers);
        }
    }

    /**
     * Utility methods for common operations
     */

    /**
     * Set request timeout
     */
    public void setTimeout(int timeoutMs) {
        this.timeout = timeoutMs;
        
        RestAssuredConfig config = RestAssured.config()
                .httpClient(HttpClientConfig.httpClientConfig()
                        .setParam("http.connection.timeout", timeout)
                        .setParam("http.socket.timeout", timeout));
        
        RestAssured.config = config;
        logger.info("Request timeout updated to: {} ms", timeout);
    }

    /**
     * Set max retry attempts
     */
    public void setMaxRetries(int maxRetries) {
        this.maxRetries = maxRetries;
        logger.info("Max retries updated to: {}", maxRetries);
    }

    /**
     * Get current base URI
     */
    public String getBaseUri() {
        return baseUri;
    }
}
