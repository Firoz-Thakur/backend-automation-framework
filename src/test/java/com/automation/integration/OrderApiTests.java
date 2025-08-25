package com.automation.integration;

import com.automation.base.BaseTest;
import com.automation.config.ConfigManager;
import com.automation.dto.Order;
import com.automation.enums.HttpStatusCode;

import io.restassured.response.Response;
import org.testng.annotations.Test;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Integration tests for Order API endpoints
 * Using JSONPlaceholder posts API as "orders" - works well enough for testing
 */
public class OrderApiTests extends BaseTest {

    private String authToken;
    private Long createdOrderId;
    private ConfigManager configManager = ConfigManager.getInstance();

    @Override
    protected void setupTestClass() {
        logger.info("Setting up OrderApiTests class");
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
        logger.info("Cleaning up OrderApiTests class");
        if (createdOrderId != null) {
            cancelTestOrder(createdOrderId);
        }
    }

    @Test(priority = 1, groups = {"smoke", "order"})
    // basic order creation test using JSONPlaceholder
    public void testCreateOrder() {
        logTestStep("Testing order creation using JSONPlaceholder posts");
        
        Map<String, Object> orderRequest = new HashMap<>();
        orderRequest.put("title", "Test Order");
        orderRequest.put("body", "This is a test order for validation");
        orderRequest.put("userId", 1);
        
        String baseUrl = configManager.getBaseUrl();
        Response response = apiClient.post(baseUrl + "/posts", orderRequest, null);
        
        responseValidator.validateStatusCode(response, HttpStatusCode.CREATED);
        responseValidator.validateFieldNotNull(response, "id");
        responseValidator.validateResponseContains(response, "title", "Test Order");
        responseValidator.validateResponseContains(response, "userId", 1);
        
        createdOrderId = response.jsonPath().getLong("id");
        
        logger.info("Order creation test completed successfully for order: {}", createdOrderId);
    }

    @Test(priority = 2, groups = {"smoke", "order"})
    // get order by ID - straightforward test
    public void testGetOrderById() {
        logTestStep("Testing order retrieval by ID using JSONPlaceholder");
        
        // Using a known post ID from JSONPlaceholder
        Long orderId = 1L;
        String baseUrl = configManager.getBaseUrl();
        Response response = apiClient.get(baseUrl + "/posts/" + orderId, null, null);
        
        responseValidator.validateStatusCode(response, HttpStatusCode.OK);
        responseValidator.validateResponseContains(response, "id", orderId.intValue());
        responseValidator.validateFieldNotNull(response, "title");
        responseValidator.validateFieldNotNull(response, "body");
        responseValidator.validateFieldNotNull(response, "userId");
        responseValidator.validateResponseTime(response, 2000);
        
        logger.info("Order retrieval test completed for ID: {}", orderId);
    }

    @Test(priority = 3, groups = {"regression", "order"})
    // update test - PUT request
    public void testUpdateOrderStatus() {
        logTestStep("Testing order update using JSONPlaceholder");
        
        // Using a known post ID from JSONPlaceholder
        Long orderId = 1L;
        
        Map<String, Object> updateData = new HashMap<>();
        updateData.put("id", orderId);
        updateData.put("title", "Updated Order Title");
        updateData.put("body", "Updated order description");
        updateData.put("userId", 1);
        
        String baseUrl = configManager.getBaseUrl();
        Response response = apiClient.put(baseUrl + "/posts/" + orderId, updateData, null);
        
        responseValidator.validateStatusCode(response, HttpStatusCode.OK);
        responseValidator.validateResponseContains(response, "title", "Updated Order Title");
        responseValidator.validateResponseContains(response, "id", orderId);
        responseValidator.validateFieldNotNull(response, "userId");
        
        logger.info("Order update test completed for ID: {}", orderId);
    }

    @Test(priority = 4, groups = {"regression", "order"})
    // list all orders - should get 100 items from JSONPlaceholder
    public void testGetAllOrders() {
        logTestStep("Testing order list retrieval using JSONPlaceholder posts");
        
        String baseUrl = configManager.getBaseUrl();
        Response response = apiClient.get(baseUrl + "/posts", null, null);
        
        responseValidator.validateStatusCode(response, HttpStatusCode.OK);
        
        // Validate response is array of posts (orders)
        List<Map<String, Object>> orders = response.jsonPath().getList("$");
        softAssertTrue(orders.size() > 0, "Should have orders in response");
        
        // Validate first order structure
        if (!orders.isEmpty()) {
            responseValidator.validateFieldNotNull(response, "[0].id");
            responseValidator.validateFieldNotNull(response, "[0].title");
            responseValidator.validateFieldNotNull(response, "[0].userId");
        }
        
        assertAllSoftAssertions();
        logger.info("Order list retrieval test completed with {} orders", orders.size());
    }

    @Test(priority = 5, groups = {"regression", "order"})
    // filter by user - using query params
    public void testGetOrdersByUser() {
        logTestStep("Testing order filtering by user using JSONPlaceholder");
        
        Long userId = 1L;
        Map<String, Object> queryParams = new HashMap<>();
        queryParams.put("userId", userId);
        
        String baseUrl = configManager.getBaseUrl();
        Response response = apiClient.get(baseUrl + "/posts", null, queryParams);
        
        responseValidator.validateStatusCode(response, HttpStatusCode.OK);
        
        // Validate response is array of posts filtered by user
        List<Map<String, Object>> orders = response.jsonPath().getList("$");
        softAssertTrue(orders.size() > 0, "Should have orders for user in response");
        
        // Validate all orders belong to the specified user
        for (int i = 0; i < orders.size(); i++) {
            responseValidator.validateResponseContains(response, "[" + i + "].userId", userId);
        }
        
        assertAllSoftAssertions();
        logger.info("Order filtering by user test completed");
    }

    @Test(priority = 6, groups = {"regression", "order"})
    // 404 test case
    public void testGetNonExistentOrder() {
        logTestStep("Testing retrieval of non-existent order");
        
        Long nonExistentOrderId = 999999L;
        String baseUrl = configManager.getBaseUrl();
        Response response = apiClient.get(baseUrl + "/posts/" + nonExistentOrderId, null, null);
        
        responseValidator.validateStatusCode(response, HttpStatusCode.NOT_FOUND);
        
        logger.info("Non-existent order test completed");
    }

    private Order createTestOrder() {
        return Order.builder()
                .userId(1L)
                .subtotal(new BigDecimal("99.99"))
                .tax(new BigDecimal("10.00"))
                .shippingCost(new BigDecimal("5.99"))
                .total(new BigDecimal("115.98"))
                .currency("USD")
                .build();
    }

    private void authenticateUser() {
        // JSONPlaceholder doesn't require authentication
        // But we can still test with a mock token for consistency
        authToken = "jsonplaceholder-mock-token";
        logger.info("Mock authentication for JSONPlaceholder API");
    }

    private void cancelTestOrder(Long orderId) {
        try {
            Map<String, String> cancelRequest = new HashMap<>();
            cancelRequest.put("status", "CANCELLED");
            cancelRequest.put("reason", "Test cleanup");
            
            Response response = apiClient.patchWithAuth("/orders/" + orderId + "/status", 
                                                       cancelRequest, authToken);
            if (response.getStatusCode() == 200) {
                logger.info("Test order {} cancelled successfully", orderId);
            } else {
                logger.warn("Failed to cancel test order {}, status: {}", orderId, response.getStatusCode());
            }
        } catch (Exception e) {
            logger.warn("Error cancelling test order {}: {}", orderId, e.getMessage());
        }
    }
}
