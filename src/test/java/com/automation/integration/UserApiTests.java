package com.automation.integration;

import com.automation.base.BaseTest;
import com.automation.config.ConfigManager;
import com.automation.enums.HttpStatusCode;

import io.restassured.response.Response;
import org.testng.annotations.Test;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Integration tests for User API endpoints
 * NOTE: These tests use ReqRes.in - pretty reliable API for testing
 */
public class UserApiTests extends BaseTest {

    private String authToken;
    private Long createdUserId;
    private ConfigManager configManager = ConfigManager.getInstance();

    @Override
    protected void setupTestClass() {
        logger.info("Setting up UserApiTests class");
        // Authenticate and get token for subsequent tests
        authenticateUser();
    }

    @Override
    protected void setupTestMethod(Method method) {
        logger.info("Setting up test method: {}", method.getName());
        // Any method-specific setup can go here
    }

    @Override
    protected void cleanupTestMethod(Method method) {
        logger.info("Cleaning up test method: {}", method.getName());
        // Any method-specific cleanup can go here
    }

    @Override
    protected void cleanupTestClass() {
        logger.info("Cleaning up UserApiTests class");
        // Clean up created test data
        if (createdUserId != null) {
            deleteTestUser(createdUserId);
        }
    }

    @Test(priority = 1, groups = {"smoke", "user"})
    public void testUserAuthentication() {
        logTestStep("Testing user authentication");
        
        Map<String, String> loginRequest = new HashMap<>();
        loginRequest.put("email", "eve.holt@reqres.in");
        loginRequest.put("password", "cityslicka");

        // Using ReqRes.in authentication endpoint
        String authUrl = configManager.getAuthApiUrl();
        Response response = apiClient.post(authUrl + "/login", loginRequest, null);
        responseValidator.validateStatusCode(response, HttpStatusCode.OK);
        responseValidator.validateFieldNotNull(response, "token");
        responseValidator.validateResponseTime(response, 3000);
        
        authToken = response.jsonPath().getString("token");
        logger.info("Authentication test completed successfully with token: {}", authToken);
    }

    @Test(priority = 2, groups = {"regression", "user"})
    // testing user creation with ReqRes API
    public void testCreateUser() {
        logTestStep("Testing user creation with valid data");
        
        Map<String, String> userRequest = new HashMap<>();
        userRequest.put("name", "John Doe");
        userRequest.put("job", "Software Engineer");
        
        String usersUrl = configManager.getUsersApiUrl();
        Response response = apiClient.post(usersUrl + "/users", userRequest, null);
        
        responseValidator.validateStatusCode(response, HttpStatusCode.CREATED);
        responseValidator.validateResponseContains(response, "name", "John Doe");
        responseValidator.validateResponseContains(response, "job", "Software Engineer");
        responseValidator.validateFieldNotNull(response, "id");
        responseValidator.validateFieldNotNull(response, "createdAt");
        
        // Store created user ID for cleanup
        createdUserId = response.jsonPath().getLong("id");
        
        logger.info("User creation test completed successfully for user: {}", userRequest.get("name"));
    }

    @Test(priority = 3, groups = {"regression", "user"})
    // validation test - checking error handling
    public void testCreateUserWithInvalidData() {
        logTestStep("Testing user creation with invalid data");
        
        Map<String, String> invalidUserRequest = new HashMap<>();
        // Missing required fields to trigger validation error
        invalidUserRequest.put("name", "");
        
        String usersUrl = configManager.getUsersApiUrl();
        Response response = apiClient.post(usersUrl + "/register", invalidUserRequest, null);
        
        responseValidator.validateStatusCode(response, HttpStatusCode.BAD_REQUEST);
        responseValidator.validateFieldNotNull(response, "error");
        responseValidator.validateResponseTime(response, 2000);
        
        logger.info("Invalid user creation test completed");
    }

    @Test(priority = 4, groups = {"regression", "user"})
    // simple get user test
    public void testGetUserById() {
        logTestStep("Testing user retrieval by ID");
        
        // Using a known user ID from ReqRes.in
        Long userId = 2L;
        String usersUrl = configManager.getUsersApiUrl();
        Response response = apiClient.get(usersUrl + "/users/" + userId, null, null);
        
        responseValidator.validateStatusCode(response, HttpStatusCode.OK);
        responseValidator.validateFieldNotNull(response, "data.id");
        responseValidator.validateFieldNotNull(response, "data.email");
        responseValidator.validateFieldNotNull(response, "data.first_name");
        responseValidator.validateFieldNotNull(response, "data.last_name");
        responseValidator.validateResponseTime(response, 2000);
        
        logger.info("User retrieval test completed for ID: {}", userId);
    }

    @Test(priority = 5, groups = {"regression", "user"})
    // get all users - should have pagination
    public void testGetAllUsers() {
        logTestStep("Testing user list retrieval");
        
        Map<String, Object> queryParams = new HashMap<>();
        queryParams.put("page", "2");
        
        String usersUrl = configManager.getUsersApiUrl();
        Response response = apiClient.get(usersUrl + "/users", null, queryParams);
        
        responseValidator.validateStatusCode(response, HttpStatusCode.OK);
        responseValidator.validateFieldNotNull(response, "data");
        responseValidator.validateFieldNotNull(response, "total");
        responseValidator.validateFieldNotNull(response, "per_page");
        
        // Validate nested response structure
        List<Map<String, Object>> users = response.jsonPath().getList("data");
        for (int i = 0; i < users.size(); i++) {
            String userPath = "data[" + i + "]";
            responseValidator.validateFieldNotNull(response, userPath + ".id");
            responseValidator.validateFieldNotNull(response, userPath + ".email");
            responseValidator.validateFieldNotNull(response, userPath + ".first_name");
            responseValidator.validateFieldNotNull(response, userPath + ".last_name");
        }
        
        logger.info("User list retrieval test completed");
    }

    @Test(priority = 6, groups = {"regression", "user"})
    // update user info test
    public void testUpdateUser() {
        logTestStep("Testing user update");
        
        // Using a known user ID from ReqRes.in
        Long userId = 2L;
        
        Map<String, String> updateData = new HashMap<>();
        updateData.put("name", "Updated Name");
        updateData.put("job", "Senior Developer");
        
        String usersUrl = configManager.getUsersApiUrl();
        Response response = apiClient.put(usersUrl + "/users/" + userId, updateData, null);
        
        responseValidator.validateStatusCode(response, HttpStatusCode.OK);
        responseValidator.validateResponseContains(response, "name", "Updated Name");
        responseValidator.validateResponseContains(response, "job", "Senior Developer");
        responseValidator.validateFieldNotNull(response, "updatedAt");
        
        logger.info("User update test completed for ID: {}", userId);
    }

    @Test(priority = 7, groups = {"regression", "user"})
    // search functionality - not sure if ReqRes supports this well
    public void testSearchUsers() {
        logTestStep("Testing user search functionality");
        
        // ReqRes.in doesn't have search, so test delayed response endpoint instead
        String usersUrl = configManager.getUsersApiUrl();
        Response response = apiClient.get(usersUrl + "/users?delay=3", null, null);
        
        responseValidator.validateStatusCode(response, HttpStatusCode.OK);
        responseValidator.validateFieldNotNull(response, "data");
        responseValidator.validateFieldNotNull(response, "total");
        
        // Validate that we get users data
        List<Map<String, Object>> users = response.jsonPath().getList("data");
        if (!users.isEmpty()) {
            for (int i = 0; i < users.size(); i++) {
                String userPath = "data[" + i + "]";
                responseValidator.validateFieldNotNull(response, userPath + ".id");
                responseValidator.validateFieldNotNull(response, userPath + ".email");
            }
        }
        
        logger.info("User search test completed");
    }

    @Test(priority = 8, groups = {"regression", "user"})
    // testing 404 scenario
    public void testGetNonExistentUser() {
        logTestStep("Testing retrieval of non-existent user");
        
        Long nonExistentUserId = 999999L;
        String usersUrl = configManager.getUsersApiUrl();
        Response response = apiClient.get(usersUrl + "/users/" + nonExistentUserId, null, null);
        
        responseValidator.validateStatusCode(response, HttpStatusCode.NOT_FOUND);
        
        logger.info("Non-existent user test completed");
    }

    /**
     * Helper methods
     */
    private void authenticateUser() {
        Map<String, String> loginRequest = new HashMap<>();
        loginRequest.put("email", "eve.holt@reqres.in");
        loginRequest.put("password", "cityslicka");

        String authUrl = configManager.getAuthApiUrl();
        Response response = apiClient.post(authUrl + "/login", loginRequest, null);
        if (response.getStatusCode() == 200) {
            authToken = response.jsonPath().getString("token");
            logger.info("Authentication successful, token obtained");
        } else {
            logger.error("Authentication failed with status: {}", response.getStatusCode());
            authToken = "mock-token-for-testing"; // Fallback for testing
        }
    }

    private void deleteTestUser(Long userId) {
        try {
            Response response = apiClient.deleteWithAuth("/users/" + userId, authToken);
            if (response.getStatusCode() == 204 || response.getStatusCode() == 200) {
                logger.info("Test user {} deleted successfully", userId);
            } else {
                logger.warn("Failed to delete test user {}, status: {}", userId, response.getStatusCode());
            }
        } catch (Exception e) {
            logger.warn("Error deleting test user {}: {}", userId, e.getMessage());
        }
    }
}
