package com.automation.integration;

import com.automation.base.BaseTest;
import com.automation.enums.HttpStatusCode;
import com.automation.mocks.WireMockManager;

import io.restassured.response.Response;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

/**
 * Integration tests for API mocking scenarios using WireMock
 */
/**
 * WireMock integration tests
 * Useful for testing without depending on external services
 */
public class MockingTests extends BaseTest {

    private WireMockManager wireMockManager;
    private String mockServerUrl;

    @Override
    protected void setupTestClass() {
        logger.info("Setting up MockingTests class");
        
        // Start WireMock server
        wireMockManager = WireMockManager.getInstance();
        wireMockManager.startServer(8091);
        mockServerUrl = wireMockManager.getServerUrl();
        
        // Update API client to use mock server
        apiClient.setBaseUri(mockServerUrl);
        
        logger.info("WireMock server started at: {}", mockServerUrl);
    }

    @Override
    protected void setupTestMethod(Method method) {
        logger.info("Setting up test method: {}", method.getName());
        // Reset mocks before each test
        wireMockManager.resetServer();
    }

    @Override
    protected void cleanupTestMethod(Method method) {
        logger.info("Cleaning up test method: {}", method.getName());
    }

    @Override
    protected void cleanupTestClass() {
        logger.info("Cleaning up MockingTests class");
        if (wireMockManager != null) {
            wireMockManager.stopServer();
        }
    }

    @Test(priority = 1, groups = {"mocking", "smoke"})
    // basic wiremock test
    public void testBasicMockResponse() {
        logTestStep("Testing basic mock response");
        
        // Setup mock
        String mockResponse = "{\"id\":1,\"name\":\"Mock Product\",\"price\":99.99}";
        wireMockManager.mockGetEndpoint("/products/1", HttpStatusCode.OK, mockResponse);
        
        // Make request
        Response response = apiClient.get("/products/1", null, null);
        
        // Validate response
        responseValidator.validateStatusCode(response, HttpStatusCode.OK);
        responseValidator.validateResponseContains(response, "id", 1);
        responseValidator.validateResponseContains(response, "name", "Mock Product");
        responseValidator.validateResponseContains(response, "price", 99.99);
        
        // Verify mock was called
        wireMockManager.verifyEndpointCalled("GET", "/products/1");
        
        logger.info("Basic mock response test completed successfully");
    }

    @Test(priority = 2, groups = {"mocking", "regression"})
    // error response mocking
    public void testMockErrorResponses() {
        logTestStep("Testing mock error responses");
        
        // Test 404 Not Found
        wireMockManager.mockNotFoundResponse("/products/999");
        Response notFoundResponse = apiClient.get("/products/999", null, null);
        responseValidator.validateStatusCode(notFoundResponse, HttpStatusCode.NOT_FOUND);
        
        // Test 500 Internal Server Error
        wireMockManager.mockServerError("/products/error");
        Response serverErrorResponse = apiClient.get("/products/error", null, null);
        responseValidator.validateStatusCode(serverErrorResponse, HttpStatusCode.INTERNAL_SERVER_ERROR);
        
        // Test 401 Unauthorized
        wireMockManager.mockUnauthorizedResponse("/products/unauthorized");
        Response unauthorizedResponse = apiClient.get("/products/unauthorized", null, null);
        responseValidator.validateStatusCode(unauthorizedResponse, HttpStatusCode.UNAUTHORIZED);
        
        logger.info("Mock error responses test completed successfully");
    }

    @Test(priority = 3, groups = {"mocking", "regression"})
    // delay simulation test
    public void testMockDelayedResponse() {
        logTestStep("Testing mock delayed response");
        
        // Setup mock with delay
        String mockResponse = "{\"message\":\"Delayed response\"}";
        wireMockManager.mockEndpointWithDelay("GET", "/slow-endpoint", 
                                            HttpStatusCode.OK, mockResponse, 2000);
        
        long startTime = System.currentTimeMillis();
        Response response = apiClient.get("/slow-endpoint", null, null);
        long responseTime = System.currentTimeMillis() - startTime;
        
        // Validate response
        responseValidator.validateStatusCode(response, HttpStatusCode.OK);
        responseValidator.validateResponseContains(response, "message", "Delayed response");
        
        // Validate delay was applied (should be at least 2 seconds)
        softAssertTrue(responseTime >= 2000, "Response should be delayed by at least 2 seconds");
        
        assertAllSoftAssertions();
        logger.info("Mock delayed response test completed successfully");
    }

    @Test(priority = 4, groups = {"mocking", "regression"})
    // POST request mocking with body validation
    public void testMockPostRequest() {
        logTestStep("Testing mock POST request with body validation");
        
        // Setup mock POST endpoint
        String expectedRequestBody = "{\"name\":\"New Product\",\"price\":29.99}";
        String mockResponse = "{\"id\":2,\"name\":\"New Product\",\"price\":29.99,\"status\":\"created\"}";
        
        wireMockManager.mockPostEndpoint("/products", HttpStatusCode.CREATED, 
                                       mockResponse, expectedRequestBody);
        
        // Create request body
        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("name", "New Product");
        requestBody.put("price", 29.99);
        
        // Make POST request
        Response response = apiClient.post("/products", requestBody, null);
        
        // Validate response
        responseValidator.validateStatusCode(response, HttpStatusCode.CREATED);
        responseValidator.validateResponseContains(response, "id", 2);
        responseValidator.validateResponseContains(response, "status", "created");
        
        // Verify mock was called
        wireMockManager.verifyEndpointCalled("POST", "/products");
        
        logger.info("Mock POST request test completed successfully");
    }

    @Test(priority = 5, groups = {"mocking", "regression"})
    // auth endpoint mocking
    public void testMockAuthentication() {
        logTestStep("Testing mock authentication endpoint");
        
        // Setup authentication mock
        String mockToken = "mock-jwt-token-123456";
        wireMockManager.mockAuthenticationEndpoint(mockToken);
        
        // Create login request
        Map<String, String> loginRequest = new HashMap<>();
        loginRequest.put("username", "testuser");
        loginRequest.put("password", "testpass");
        
        // Make authentication request
        Response response = apiClient.post("/auth/login", loginRequest, null);
        
        // Validate response
        responseValidator.validateStatusCode(response, HttpStatusCode.OK);
        responseValidator.validateResponseContains(response, "token", mockToken);
        responseValidator.validateResponseContains(response, "tokenType", "Bearer");
        responseValidator.validateFieldNotNull(response, "expiresIn");
        
        logger.info("Mock authentication test completed successfully");
    }

    @Test(priority = 6, groups = {"mocking", "regression"})
    // connection fault simulation
    public void testMockConnectionFault() {
        logTestStep("Testing mock connection fault");
        
        // Setup mock with connection fault
        wireMockManager.mockEndpointWithFault("GET", "/fault-endpoint");
        
        // Expect connection failure
        try {
            Response response = apiClient.get("/fault-endpoint", null, null);
            // If we get here, the fault didn't work as expected
            softAssertTrue(false, "Expected connection fault but got response");
        } catch (Exception e) {
            // This is expected behavior for connection fault
            logger.info("Connection fault handled correctly: {}", e.getMessage());
            softAssertTrue(true, "Connection fault was properly simulated");
        }
        
        assertAllSoftAssertions();
        logger.info("Mock connection fault test completed successfully");
    }

    @Test(priority = 7, groups = {"mocking", "regression"})
    // request verification test
    public void testMockRequestVerification() {
        logTestStep("Testing mock request verification");
        
        // Setup mock
        String mockResponse = "{\"data\":\"test\"}";
        wireMockManager.mockGetEndpoint("/verify-endpoint", HttpStatusCode.OK, mockResponse);
        
        // Make multiple requests
        apiClient.get("/verify-endpoint", null, null);
        apiClient.get("/verify-endpoint", null, null);
        apiClient.get("/verify-endpoint", null, null);
        
        // Verify call count
        int callCount = wireMockManager.getRequestCount("GET", "/verify-endpoint");
        softAssertEquals(callCount, 3, "Endpoint should be called exactly 3 times");
        
        // Verify specific number of calls
        wireMockManager.verifyEndpointCalled("GET", "/verify-endpoint", 3);
        
        assertAllSoftAssertions();
        logger.info("Mock request verification test completed successfully");
    }

    @Test(priority = 8, groups = {"mocking", "regression"})
    // dynamic response test - quite advanced
    public void testDynamicMockResponses() {
        logTestStep("Testing dynamic mock responses");
        
        // Setup different mocks for different scenarios
        String successResponse = "{\"status\":\"success\",\"data\":\"valid user\"}";
        String errorResponse = "{\"status\":\"error\",\"message\":\"invalid user\"}";
        
        wireMockManager.mockGetEndpoint("/users/valid-user", HttpStatusCode.OK, successResponse);
        wireMockManager.mockGetEndpoint("/users/invalid-user", HttpStatusCode.BAD_REQUEST, errorResponse);
        
        // Test valid user
        Response validResponse = apiClient.get("/users/valid-user", null, null);
        responseValidator.validateStatusCode(validResponse, HttpStatusCode.OK);
        responseValidator.validateResponseContains(validResponse, "status", "success");
        
        // Test invalid user
        Response invalidResponse = apiClient.get("/users/invalid-user", null, null);
        responseValidator.validateStatusCode(invalidResponse, HttpStatusCode.BAD_REQUEST);
        responseValidator.validateResponseContains(invalidResponse, "status", "error");
        
        logger.info("Dynamic mock responses test completed successfully");
    }
}
