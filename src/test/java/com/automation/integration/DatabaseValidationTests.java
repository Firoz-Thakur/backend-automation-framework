package com.automation.integration;

import com.automation.base.BaseTest;
import com.automation.dto.User;
import com.automation.enums.HttpStatusCode;

import io.restassured.response.Response;
import org.testng.annotations.Test;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Integration tests for validating API responses against database data
 */
/**
 * Database validation tests
 * NOTE: These require a DB connection - currently disabled
 */
public class DatabaseValidationTests extends BaseTest {

    private String authToken;

    @Override
    protected void setupTestClass() {
        logger.info("Setting up DatabaseValidationTests class");
        authenticateUser();
    }

    @Override
    protected void setupTestMethod(Method method) {
        logger.info("Setting up test method: {}", method.getName());
    }

    @Override
    protected void cleanupTestMethod(Method method) {
        logger.info("Cleaning up test method: {}", method.getName());
    }

    @Override
    protected void cleanupTestClass() {
        logger.info("Cleaning up DatabaseValidationTests class");
    }

    @Test(priority = 1, groups = {"database", "regression"})
    // user data consistency check
    public void testUserDataConsistency() {
        logTestStep("Testing user data consistency between API and database");
        
        // Get user from API
        Response apiResponse = apiClient.getWithAuth("/users/1", authToken, null);
        responseValidator.validateStatusCode(apiResponse, HttpStatusCode.OK);
        
        // Get same user from database
        String dbQuery = "SELECT id, username, email, first_name, last_name, is_active FROM users WHERE id = ?";
        Map<String, Object> dbResult = databaseService.executeQuerySingle(dbQuery, 1L);
        
        // Validate consistency
        softAssertEquals(apiResponse.jsonPath().getLong("id"), 
                        ((Number) dbResult.get("id")).longValue(), 
                        "User ID should match between API and DB");
        
        softAssertEquals(apiResponse.jsonPath().getString("username"), 
                        dbResult.get("username"), 
                        "Username should match between API and DB");
        
        softAssertEquals(apiResponse.jsonPath().getString("email"), 
                        dbResult.get("email"), 
                        "Email should match between API and DB");
        
        softAssertEquals(apiResponse.jsonPath().getString("firstName"), 
                        dbResult.get("first_name"), 
                        "First name should match between API and DB");
        
        softAssertEquals(apiResponse.jsonPath().getString("lastName"), 
                        dbResult.get("last_name"), 
                        "Last name should match between API and DB");
        
        softAssertEquals(apiResponse.jsonPath().getBoolean("isActive"), 
                        dbResult.get("is_active"), 
                        "Active status should match between API and DB");
        
        assertAllSoftAssertions();
        logger.info("User data consistency test completed successfully");
    }

    @Test(priority = 2, groups = {"database", "regression"})
    // product data validation
    public void testProductDataConsistency() {
        logTestStep("Testing product data consistency between API and database");
        
        // Get product from API
        Response apiResponse = apiClient.get("/products/1", null, null);
        responseValidator.validateStatusCode(apiResponse, HttpStatusCode.OK);
        
        // Get same product from database
        String dbQuery = "SELECT id, name, description, price, currency, stock_quantity, is_available FROM products WHERE id = ?";
        Map<String, Object> dbResult = databaseService.executeQuerySingle(dbQuery, 1L);
        
        // Validate consistency
        softAssertEquals(apiResponse.jsonPath().getLong("id"), 
                        ((Number) dbResult.get("id")).longValue(), 
                        "Product ID should match between API and DB");
        
        softAssertEquals(apiResponse.jsonPath().getString("name"), 
                        dbResult.get("name"), 
                        "Product name should match between API and DB");
        
        softAssertEquals(apiResponse.jsonPath().getString("description"), 
                        dbResult.get("description"), 
                        "Product description should match between API and DB");
        
        softAssertEquals(apiResponse.jsonPath().getDouble("price"), 
                        ((Number) dbResult.get("price")).doubleValue(), 
                        "Product price should match between API and DB");
        
        assertAllSoftAssertions();
        logger.info("Product data consistency test completed successfully");
    }

    @Test(priority = 3, groups = {"database", "regression"})
    // order data with joins validation
    public void testOrderDataWithJoins() {
        logTestStep("Testing order data with joins validation");
        
        // Get order with items from API
        Response apiResponse = apiClient.getWithAuth("/orders/1", authToken, null);
        responseValidator.validateStatusCode(apiResponse, HttpStatusCode.OK);
        
        // Get order with items from database using joins
        String orderQuery = "SELECT o.id, o.order_number, o.status, o.total, u.username " +
                           "FROM orders o JOIN users u ON o.user_id = u.id WHERE o.id = ?";
        Map<String, Object> orderResult = databaseService.executeQuerySingle(orderQuery, 1L);
        
        String itemsQuery = "SELECT oi.quantity, oi.unit_price, p.name as product_name " +
                           "FROM order_items oi JOIN products p ON oi.product_id = p.id " +
                           "WHERE oi.order_id = ?";
        List<Map<String, Object>> itemsResult = databaseService.executeQuery(itemsQuery, 1L);
        
        // Validate order data
        softAssertEquals(apiResponse.jsonPath().getLong("id"), 
                        ((Number) orderResult.get("id")).longValue(), 
                        "Order ID should match");
        
        softAssertEquals(apiResponse.jsonPath().getString("orderNumber"), 
                        orderResult.get("order_number"), 
                        "Order number should match");
        
        // Validate items count
        List<?> apiItems = apiResponse.jsonPath().getList("items");
        softAssertEquals(apiItems != null ? apiItems.size() : 0, 
                        itemsResult.size(), 
                        "Order items count should match");
        
        assertAllSoftAssertions();
        logger.info("Order data with joins validation test completed successfully");
    }

    @Test(priority = 4, groups = {"database", "regression"})
    // check if API creates correct DB records
    public void testDataCreationValidation() {
        logTestStep("Testing data creation validation in database");
        
        // Create user via API
        User newUser = User.builder()
                .username("dbtest_user")
                .email("dbtest@example.com")
                .firstName("DB")
                .lastName("Test")
                .isActive(true)
                .build();
        
        Response createResponse = apiClient.postWithAuth("/users", newUser, authToken);
        responseValidator.validateStatusCode(createResponse, HttpStatusCode.CREATED);
        
        Long userId = createResponse.jsonPath().getLong("id");
        
        // Validate in database
        String dbQuery = "SELECT username, email, first_name, last_name, is_active FROM users WHERE id = ?";
        Map<String, Object> dbResult = databaseService.executeQuerySingle(dbQuery, userId);
        
        softAssertNotNull(dbResult, "User should exist in database");
        softAssertEquals(dbResult.get("username"), newUser.getUsername(), "Username should match in DB");
        softAssertEquals(dbResult.get("email"), newUser.getEmail(), "Email should match in DB");
        softAssertEquals(dbResult.get("first_name"), newUser.getFirstName(), "First name should match in DB");
        softAssertEquals(dbResult.get("last_name"), newUser.getLastName(), "Last name should match in DB");
        softAssertEquals(dbResult.get("is_active"), newUser.getIsActive(), "Active status should match in DB");
        
        // Cleanup
        databaseService.executeUpdate("DELETE FROM users WHERE id = ?", userId);
        
        assertAllSoftAssertions();
        logger.info("Data creation validation test completed successfully");
    }

    @Test(priority = 5, groups = {"database", "regression"})
    // aggregation testing
    public void testAggregationValidation() {
        logTestStep("Testing aggregation validation against database");
        
        // Get user count from API
        Response apiResponse = apiClient.getWithAuth("/users/stats", authToken, null);
        responseValidator.validateStatusCode(apiResponse, HttpStatusCode.OK);
        
        // Get user count from database
        String countQuery = "SELECT COUNT(*) as total_users, " +
                           "COUNT(CASE WHEN is_active = true THEN 1 END) as active_users, " +
                           "COUNT(CASE WHEN is_active = false THEN 1 END) as inactive_users " +
                           "FROM users";
        Map<String, Object> dbStats = databaseService.executeQuerySingle(countQuery);
        
        // Validate counts
        softAssertEquals(apiResponse.jsonPath().getInt("totalUsers"), 
                        ((Number) dbStats.get("total_users")).intValue(), 
                        "Total users count should match");
        
        softAssertEquals(apiResponse.jsonPath().getInt("activeUsers"), 
                        ((Number) dbStats.get("active_users")).intValue(), 
                        "Active users count should match");
        
        softAssertEquals(apiResponse.jsonPath().getInt("inactiveUsers"), 
                        ((Number) dbStats.get("inactive_users")).intValue(), 
                        "Inactive users count should match");
        
        assertAllSoftAssertions();
        logger.info("Aggregation validation test completed successfully");
    }

    @Test(priority = 6, groups = {"database", "regression"})
    // transaction integrity test
    public void testTransactionIntegrity() {
        logTestStep("Testing transaction integrity");
        
        // Start database transaction for validation
        databaseService.beginTransaction();
        
        try {
            // Get initial counts
            int initialUserCount = databaseService.getRecordCount("users", null);
            
            // Create user via API
            User newUser = User.builder()
                    .username("transaction_test")
                    .email("transaction@example.com")
                    .firstName("Transaction")
                    .lastName("Test")
                    .isActive(true)
                    .build();
            
            Response createResponse = apiClient.postWithAuth("/users", newUser, authToken);
            
            if (createResponse.getStatusCode() == 201) {
                // Verify count increased
                int newUserCount = databaseService.getRecordCount("users", null);
                softAssertEquals(newUserCount, initialUserCount + 1, "User count should increase by 1");
                
                // Clean up the created user
                Long userId = createResponse.jsonPath().getLong("id");
                Response deleteResponse = apiClient.deleteWithAuth("/users/" + userId, authToken);
                
                if (deleteResponse.getStatusCode() == 200 || deleteResponse.getStatusCode() == 204) {
                    // Verify count is back to original
                    int finalUserCount = databaseService.getRecordCount("users", null);
                    softAssertEquals(finalUserCount, initialUserCount, "User count should be back to original");
                }
            }
            
            databaseService.commitTransaction();
            
        } catch (Exception e) {
            databaseService.rollbackTransaction();
            throw e;
        }
        
        assertAllSoftAssertions();
        logger.info("Transaction integrity test completed successfully");
    }

    private void authenticateUser() {
        Map<String, String> loginRequest = new HashMap<>();
        loginRequest.put("username", "admin");
        loginRequest.put("password", "password123");

        Response response = apiClient.post("/auth/login", loginRequest, null);
        if (response.getStatusCode() == 200) {
            authToken = response.jsonPath().getString("token");
            logger.info("Authentication successful, token obtained");
        } else {
            logger.error("Authentication failed with status: {}", response.getStatusCode());
            authToken = "mock-token-for-testing";
        }
    }
}
